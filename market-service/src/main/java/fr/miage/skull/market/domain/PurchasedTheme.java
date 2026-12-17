package fr.miage.skull.market.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

/** Un thème acheté est débloqué pour tous les joueurs : la clé est donc le code du thème. */
@Entity
public class PurchasedTheme {
    @Id
    private String code;
    private Long purchasedBy;
    private Instant purchasedAt;

    protected PurchasedTheme() {}

    public PurchasedTheme(String code, Long purchasedBy, Instant purchasedAt) {
        this.code = code;
        this.purchasedBy = purchasedBy;
        this.purchasedAt = purchasedAt;
    }

    public String getCode() { return code; }
    public Long getPurchasedBy() { return purchasedBy; }
    public Instant getPurchasedAt() { return purchasedAt; }
}
