package org.example.bot;

import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class CommandListener extends ListenerAdapter {
    private final GitHubService gh;
    private final String guildId;


    public CommandListener(GitHubService gh, String guildId) {
        this.gh = gh;
        this.guildId = guildId;
    }

    @Override
    public void onReady(net.dv8tion.jda.api.events.session.ReadyEvent event) {
        // registra comando /search (global ou por guild)
        var client = event.getJDA();
        var cmd = Commands.slash("search", "Pesquisar repositórios públicos relacionados a Roblox (open-source)")
                .addOption(net.dv8tion.jda.api.interactions.commands.OptionType.STRING, "termo", "termo de pesquisa (ex: inventory, ui)", false)
                .addOption(net.dv8tion.jda.api.interactions.commands.OptionType.INTEGER, "limite", "quantos resultados (1-10)", false);

        if (guildId != null && !guildId.isBlank()) {
            client.updateCommands().addCommands(cmd).queue();
            System.out.println("Comando registrado (guild/local).");
        } else {
            client.updateCommands().addCommands(cmd).queue();
            System.out.println("Comando registrado (global).");
        }
    }

    @Override
    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        if (!event.getName().equals("search")) return;

        event.deferReply().queue();
        String termo = event.getOption("termo") == null ? "" : event.getOption("termo").getAsString();
        int limite = event.getOption("limite") == null ? 6 : (int) event.getOption("limite").getAsLong();
        limite = Math.max(1, Math.min(10, limite));

        try {
            List<GitHubService.RepoInfo> items = gh.searchRepos(termo, limite);
            if (items.isEmpty()) {
                event.getHook().sendMessage("Nenhum repositório encontrado com esses critérios.").queue();
                return;
            }

            List<GitHubService.RepoInfo> filtered = items.stream().filter(r -> r.licenseApproved).toList();
            boolean warned = false;
            if (filtered.isEmpty()) {
                filtered = items;
                warned = true;
            }

            var toShow = filtered.subList(0, Math.min(filtered.size(), limite));
            for (GitHubService.RepoInfo r : toShow) {
                EmbedBuilder eb = new EmbedBuilder();
                eb.setTitle(r.fullName, r.url);
                eb.setDescription(r.description == null ? "Sem descrição" : (r.description.length() > 300 ? r.description.substring(0, 297) + "..." : r.description));
                eb.addField("Estrelas", String.valueOf(r.stars), true);
                eb.addField("Licença", r.license == null ? "Sem licença" : r.license, true);
                eb.addField("Forks / Issues", r.forks + " / " + r.openIssues, true);
                if (r.pushedAt != null) {
                    eb.setFooter("Último push: " + r.getPushedAtAsOffset().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                }
                event.getHook().sendMessageEmbeds(eb.build()).queue();
            }

            if (warned) {
                event.getHook().sendMessage("Atenção: nenhum dos repositórios retornados tinha uma licença aberta conhecida — proceda com cuidado.").queue();
            }

        } catch (IOException e) {
            e.printStackTrace();
            event.getHook().sendMessage("Erro ao buscar no GitHub: " + e.getMessage()).queue();
        }
    }
}
