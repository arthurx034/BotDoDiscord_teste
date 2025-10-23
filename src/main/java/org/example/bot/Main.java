package org.example.bot;

import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.requests.GatewayIntent;

public class Main {
    public static void main(String[] args) throws Exception {
        String discordToken = System.getenv("DISCORD_TOKEN");
        String githubToken = System.getenv("GITHUB_TOKEN");
        String guildId = System.getenv("GUILD_ID"); // opcional para registrar comandos localmente

        if (discordToken == null || githubToken == null) {
            System.err.println("Defina DISCORD_TOKEN e GITHUB_TOKEN como variáveis de ambiente.");
            System.exit(1);
        }

        var jda = JDABuilder.createDefault(discordToken,
                        GatewayIntent.GUILD_MESSAGES,
                        GatewayIntent.GUILD_MEMBERS)
                .setActivity(Activity.playing("Pesquisando repositórios Roblox"))
                .build()
                .awaitReady();

        // serviço que fala com o GitHub
        GitHubService gh = new GitHubService(githubToken);

        // registra listener
        jda.addEventListener(new CommandListener(gh, guildId));

        System.out.println("Bot iniciado.");
    }
}
