package org.example.bot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class GitHubService {
    private static final String API = "https://api.github.com";
    private final OkHttpClient client = new OkHttpClient();
    private final String token;
    private final ObjectMapper mapper = new ObjectMapper();
    private final List<String> allowedLicenses = List.of("MIT", "Apache-2.0", "BSD-3-Clause", "BSD-2-Clause", "ISC", "Unlicense");

    public GitHubService(String token) {
        this.token = token;
    }

    public List<RepoInfo> searchRepos(String term, int perPage) throws IOException {
        // montar query: <term> in:name,description,readme language:Lua topic:roblox
        List<String> qParts = new ArrayList<>();
        if (term != null && !term.isBlank()) qParts.add(term + " in:name,description,readme");
        qParts.add("language:Lua");
        qParts.add("topic:roblox");
        String q = String.join(" ", qParts);

        HttpUrl url = HttpUrl.parse(API + "/search/repositories").newBuilder()
                .addQueryParameter("q", q)
                .addQueryParameter("sort", "pushed")
                .addQueryParameter("order", "desc")
                .addQueryParameter("per_page", String.valueOf(perPage))
                .build();

        Request req = new Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.github+json")
                .header("Authorization", "Bearer " + token)
                .build();

        try (Response resp = client.newCall(req).execute()) {
            if (!resp.isSuccessful()) {
                throw new IOException("GitHub API erro: " + resp.code() + " - " + resp.message());
            }
            String body = resp.body().string();
            JsonNode root = mapper.readTree(body);
            JsonNode items = root.get("items");
            List<RepoInfo> out = new ArrayList<>();
            if (items != null && items.isArray()) {
                for (JsonNode it : items) {
                    String fullName = it.path("full_name").asText();
                    String htmlUrl = it.path("html_url").asText();
                    String description = it.path("description").asText(null);
                    int stars = it.path("stargazers_count").asInt(0);
                    String pushedAt = it.path("pushed_at").asText(null);
                    JsonNode licenseNode = it.path("license");
                    String license = licenseNode.isMissingNode() || licenseNode.isNull() ? null : licenseNode.path("spdx_id").asText(null);
                    int forks = it.path("forks_count").asInt(0);
                    int openIssues = it.path("open_issues_count").asInt(0);

                    boolean approved = license != null && allowedLicenses.contains(license);

                    RepoInfo r = new RepoInfo(fullName, htmlUrl, description, stars, pushedAt, license, approved, forks, openIssues);
                    out.add(r);
                }
            }
            return out;
        }
    }

    public static class RepoInfo {
        public final String fullName, url, description, pushedAt, license;
        public final int stars, forks, openIssues;
        public final boolean licenseApproved;

        public RepoInfo(String fullName, String url, String description, int stars, String pushedAt, String license, boolean licenseApproved, int forks, int openIssues) {
            this.fullName = fullName;
            this.url = url;
            this.description = description;
            this.stars = stars;
            this.pushedAt = pushedAt;
            this.license = license;
            this.licenseApproved = licenseApproved;
            this.forks = forks;
            this.openIssues = openIssues;
        }

        public OffsetDateTime getPushedAtAsOffset() {
            if (pushedAt == null) return null;
            return OffsetDateTime.parse(pushedAt);
        }
    }
}
