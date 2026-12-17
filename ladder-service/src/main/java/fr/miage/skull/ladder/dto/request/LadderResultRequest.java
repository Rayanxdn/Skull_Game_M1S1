package fr.miage.skull.ladder.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public record LadderResultRequest(
        @NotBlank(message = "L'identifiant de partie est obligatoire")
        String gameId,

        @NotNull(message = "La date de fin de partie est obligatoire")
        Instant finishedAt,

        @Min(value = 0, message = "Le nombre de manches ne peut pas être négatif")
        int rounds,

        @NotEmpty(message = "La liste des participants ne peut pas être vide")
        @Valid
        List<LadderParticipantRequest> participants
) {}
