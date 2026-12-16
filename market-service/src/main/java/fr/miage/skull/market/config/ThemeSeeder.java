package fr.miage.skull.market.config;

import fr.miage.skull.market.domain.Theme;
import fr.miage.skull.market.domain.ThemeRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
class ThemeSeeder implements ApplicationRunner {

    private final ThemeRepository repo;

    ThemeSeeder(ThemeRepository repo) {
        this.repo = repo;
    }

    @Override
    public void run(ApplicationArguments args) {

        // Themes gratuits
        save("CLASSIC", "Classique", 0, true);
        save("MUERTOS", "Día de Muertos", 0, true);
        save("CELTIQUE", "Celtique", 0, true);

        // Themes payants existants
        save("NEON", "Néon", 100, false);
        save("SAMOURAI", "Samouraï", 150, false);
        save("GOTHIQUE", "Gothique", 200, false);

        // Nouveaux themes culturels
        save("PHARAON", "Pharaon", 150, false);
        save("VIKING", "Viking", 150, false);
        save("ZELLIGE", "Zellige", 200, false);
        save("MAYA", "Maya", 200, false);
        save("KENTE", "Kente", 200, false);
        save("RANGOLI", "Rangoli", 250, false);
        save("OLYMPE", "Olympe", 250, false);
        save("PORCELAINE", "Porcelaine", 250, false);
        save("PERSAN", "Persan", 300, false);
    }

    private void save(String code, String name,
                      int price, boolean base) {

        if (!repo.existsById(code)) {
            repo.save(new Theme(code, name, price, base));
        }
    }
}