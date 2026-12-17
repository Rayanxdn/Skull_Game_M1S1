package fr.miage.skull.player.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;

public class PlayerUpdateDto {
    /** null = pseudo inchangé. */
    @Pattern(regexp = "[\\p{L}\\p{N}][\\p{L}\\p{N} ._'-]{0,22}[\\p{L}\\p{N}._'-]",
            message = "Le pseudo doit faire 2 à 24 caractères (lettres, chiffres, espaces, . _ ' -) et commencer par une lettre ou un chiffre")
    private String pseudo;

    /** null = avatar inchangé. Liste fermée : emblème-couleur, jamais de fichier ni d'URL. */
    @Pattern(regexp = "(owl|fox|compass|mask|crown|astrolabe)-(brass|sky|emerald|coral|amber|ivory)",
            message = "Avatar inconnu")
    private String avatar;

    @Email(message = "Format d'email invalide")
    private String email;

    private String password;

    public String getPseudo() {
        return pseudo;
    }

    public void setPseudo(String pseudo) {
        this.pseudo = pseudo;
    }

    public @Email(message = "Format d'email invalide") String getEmail() {
        return email;
    }

    public void setEmail(@Email(message = "Format d'email invalide") String email) {
        this.email = email;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
