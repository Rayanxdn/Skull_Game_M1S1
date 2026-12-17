package fr.miage.skull.ladder.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record LadderParticipantRequest(
        @Min(value = 0, message = "Le numéro de siège doit être positif ou nul")
        int seat,

        Long playerId, // Vide ou null pour une IA.

        @NotBlank(message = "Le nom affiché est obligatoire")
        String displayName,

        boolean ai,

        boolean forfeited,

        boolean winner,

        @Min(value = 0, message = "Le score ne peut pas être négatif")
        int points,

        @Min(value = 0, message = "Le nombre de disques restants ne peut pas être négatif")
        int discsLeft
) {}