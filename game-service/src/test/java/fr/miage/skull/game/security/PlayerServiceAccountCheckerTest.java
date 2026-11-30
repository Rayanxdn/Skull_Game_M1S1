package fr.miage.skull.game.security;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Vrai échange HTTP avec un faux player-service local : réponses 200, 403, 401, 404 et 500, et serveur éteint. */
class PlayerServiceAccountCheckerTest {

    private HttpServer server;
    private volatile int answer = 200;
    private volatile String receivedAuthorization;
    private volatile int calls;
    private String baseUrl;

    @BeforeEach
    void startFakePlayerService() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/players/7", exchange -> {
            calls++;
            receivedAuthorization = exchange.getRequestHeaders().getFirst("Authorization");
            exchange.sendResponseHeaders(answer, -1);
            exchange.close();
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopFakePlayerService() {
        server.stop(0);
    }

    private AccountStatusChecker checker() {
        return new PlayerServiceAccountChecker(baseUrl, true);
    }

    @Test
    void compteActif_200_actif_etLeJetonEstTransmis() {
        answer = 200;

        assertEquals(AccountStatusChecker.Status.ACTIVE, checker().check("mon-jeton", 7L));
        assertEquals("Bearer mon-jeton", receivedAuthorization);
    }

    @Test
    void compteBanni_403_rejete() {
        answer = 403;

        assertEquals(AccountStatusChecker.Status.REJECTED, checker().check("mon-jeton", 7L));
    }

    @Test
    void compteSupprime_401_ou_404_rejete() {
        answer = 401;
        assertEquals(AccountStatusChecker.Status.REJECTED, checker().check("mon-jeton", 7L));

        answer = 404;
        assertEquals(AccountStatusChecker.Status.REJECTED, checker().check("mon-jeton", 7L));
    }

    @Test
    void erreurServeur_500_indisponible() {
        answer = 500;

        assertEquals(AccountStatusChecker.Status.UNAVAILABLE, checker().check("mon-jeton", 7L));
    }

    @Test
    void playerServiceEteint_indisponible() {
        AccountStatusChecker checker = checker();
        server.stop(0);

        assertEquals(AccountStatusChecker.Status.UNAVAILABLE, checker.check("mon-jeton", 7L));
    }

    @Test
    void verificationDesactivee_actif_sansAppel() {
        AccountStatusChecker disabled = new PlayerServiceAccountChecker(baseUrl, false);

        assertEquals(AccountStatusChecker.Status.ACTIVE, disabled.check("mon-jeton", 7L));
        assertEquals(0, calls);
        assertNull(receivedAuthorization);
    }
}
