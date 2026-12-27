package com.clienthub.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.clienthub.config.DemoData;
import com.clienthub.support.DatabaseTest;
import com.clienthub.support.TestDatabase;
import com.clienthub.user.CurrentUser;
import java.io.File;
import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleState;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

/** Starts a real Tomcat, logs in as each role and opens every page that its links reach. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS) // one Tomcat for all tests in this class
class PagesIT extends DatabaseTest {

    private static final String[] SETTINGS = {"db.url", "db.user", "db.password", "spring.profiles.active"};
    private static final Pattern LINK = Pattern.compile("href=\"([^\"#]+)\"");
    private static final Pattern TOKEN = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"");
    private static final int MAX_PAGES = 200;

    @Autowired
    private DemoData demoData;

    @Autowired
    private TransactionTemplate transaction;

    private Tomcat tomcat;
    private String base;

    @BeforeAll
    void start() throws Exception {
        clock.set(Instant.now());
        if (jdbc.queryForObject("select count(*) from app_user where email = 'manager@clienthub.test'",
                Integer.class) == 0) {
            transaction.executeWithoutResult(status -> demoData.create());
        }
        String[] values = {TestDatabase.URL, TestDatabase.USER, TestDatabase.PASSWORD, "test"};
        for (int i = 0; i < SETTINGS.length; i++) {
            System.setProperty(SETTINGS[i], values[i]);
        }
        tomcat = new Tomcat();
        tomcat.setBaseDir(Files.createTempDirectory("clienthub-pages").toString());
        tomcat.setPort(0);
        Context app = tomcat.addWebapp("", new File("src/main/webapp").getAbsolutePath());
        app.setParentClassLoader(getClass().getClassLoader());
        StandardRoot resources = new StandardRoot(app);
        resources.addPreResources(new DirResourceSet(resources, "/WEB-INF/classes",
                new File("target/classes").getAbsolutePath(), "/"));
        app.setResources(resources);
        tomcat.getConnector();
        tomcat.start();
        assertThat(app.getState()).isEqualTo(LifecycleState.STARTED);
        base = "http://localhost:" + tomcat.getConnector().getLocalPort();
    }

    @AfterAll
    void stop() throws Exception {
        tomcat.stop();
        tomcat.destroy();
        for (String setting : SETTINGS) {
            System.clearProperty(setting);
        }
    }

    @Test
    void everyPageWorksForEveryRole() throws Exception {
        Map<String, Integer> opened = new HashMap<>();
        for (String email : new String[]{"manager@clienthub.test", "asha@clienthub.test", "priya@saffron.test",
                "admin@clienthub.test"}) {
            opened.put(email, openEverything(logIn(email), email.startsWith("priya")));
        }
        assertThat(opened.values()).allMatch(pages -> pages > 15);
    }

    @Test
    void typedHtmlIsShownAsText() throws Exception {
        HttpClient client = logIn("priya@saffron.test");
        String form = open(client, "/tickets/new").body();
        Matcher category = Pattern.compile("<option value=\"(\\d+)\"").matcher(form);
        assertThat(category.find()).isTrue();
        HttpResponse<String> answer = post(client, "/tickets", form, Map.of("title", "<script>alert(1)</script>",
                "description", "\"><img src=x>", "categoryId", category.group(1), "priority", "HIGH"));
        assertThat(answer.statusCode()).isEqualTo(302);
        String page = open(client, URI.create(answer.headers().firstValue("Location").orElseThrow()).getPath()).body();
        assertThat(page).contains("&lt;script&gt;alert(1)")
                .doesNotContain("<script>alert(1)", "<img src=x>");
    }

    @Test
    void aUserWhoIsSwitchedOffIsLoggedOutAtOnce() throws Exception {
        CurrentUser engineer = fixtures.engineer();
        HttpClient staff = logIn(engineer.getUsername(), "secret");
        assertThat(open(staff, "/timesheets").body()).contains("<h1>My time");

        HttpClient admin = logIn("admin@clienthub.test");
        String form = open(admin, "/admin/users/" + engineer.getId()).body();
        HttpResponse<String> saved = post(admin, "/admin/users", form, Map.of("id", engineer.getId().toString(),
                "email", engineer.getUsername(), "fullName", engineer.getFullName(), "role", "ENGINEER",
                "_active", "on")); // an empty checkbox sends only _active
        assertThat(saved.statusCode()).isEqualTo(302);

        assertThat(open(staff, "/timesheets").body()).contains("Your account was changed");
        String login = open(staff, "/login").body();
        assertThat(post(staff, "/login", login, Map.of("email", engineer.getUsername(), "password", "secret"))
                .headers().firstValue("Location").orElseThrow()).endsWith("/login?error");
    }

    /** Follows all links. A page that breaks while it is drawn has no closing tag or a wrong status. */
    private int openEverything(HttpClient client, boolean isClient) throws Exception {
        Set<String> seen = new HashSet<>(Set.of("/"));
        Queue<String> next = new ArrayDeque<>(seen);
        int count = 0;
        while (!next.isEmpty() && count < MAX_PAGES) {
            String path = next.remove();
            HttpResponse<String> page = open(client, path);
            assertThat(page.statusCode()).as(path).isEqualTo(200);
            count++;
            if (path.endsWith("/pdf")) {
                continue;
            }
            assertThat(page.body().stripTrailing()).as(path).endsWith("</html>");
            if (isClient) {
                assertThat(page.body()).as(path).doesNotContain("The index was dropped"); // the internal demo note
            }
            Matcher links = LINK.matcher(page.body());
            while (links.find()) {
                String link = links.group(1).replace("&amp;", "&");
                if (link.startsWith("?")) {
                    link = path.split("\\?")[0] + link;
                }
                if (link.startsWith("/") && !link.startsWith("/assets/") && seen.add(link)) {
                    next.add(link);
                }
            }
        }
        return count;
    }

    private HttpClient logIn(String email) throws Exception {
        return logIn(email, "Demo@123");
    }

    private HttpClient logIn(String email, String password) throws Exception {
        HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
        String form = open(client, "/login").body();
        HttpResponse<String> answer = post(client, "/login", form, Map.of("email", email, "password", password));
        assertThat(answer.headers().firstValue("Location").orElseThrow()).doesNotContain("login");
        return client;
    }

    /** Follows redirects by hand, because "/" sends each role to its start page. */
    private HttpResponse<String> open(HttpClient client, String path) throws IOException, InterruptedException {
        HttpResponse<String> answer = client.send(HttpRequest.newBuilder(URI.create(base + path)).build(),
                HttpResponse.BodyHandlers.ofString());
        if (answer.statusCode() != 302) {
            return answer;
        }
        URI target = URI.create(base + path).resolve(answer.headers().firstValue("Location").orElseThrow());
        return open(client, target.getRawPath() + (target.getRawQuery() == null ? "" : "?" + target.getRawQuery()));
    }

    private HttpResponse<String> post(HttpClient client, String path, String form, Map<String, String> fields)
            throws IOException, InterruptedException {
        Matcher token = TOKEN.matcher(form);
        assertThat(token.find()).isTrue();
        StringBuilder body = new StringBuilder("_csrf=" + encode(token.group(1)));
        fields.forEach((name, value) -> body.append('&').append(name).append('=').append(encode(value)));
        return client.send(HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
