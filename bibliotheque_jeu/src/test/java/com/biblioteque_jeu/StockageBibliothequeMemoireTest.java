package com.biblioteque_jeu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.biblioteque_jeu.adapters.memoire.StockageBibliothequeMemoire;

class StockageBibliothequeMemoireTest {

    private StockageBibliothequeMemoire stockage;

    @BeforeEach
    void initialiser() {
        stockage = new StockageBibliothequeMemoire();
    }

    @Test
    void creerJeuAjouteLeStock() {
        stockage.creerJeu("J1", "Minecraft", "Sandbox", 3);

        assertEquals(3, stockage.getQuantite("J1"));
        assertEquals(1, stockage.getJeuxBibliotheque().size());
        assertEquals("J1", stockage.getJeuxBibliotheque().get(0).getId());
    }

    @Test
    void emprunterDiminueLeStockEtAjouteLemprunt() {
        stockage.creerJeu("J1", "Minecraft", "Sandbox", 2);

        stockage.emprunterJeu("Alice", "J1");

        assertEquals(1, stockage.getQuantite("J1"));
        assertEquals(1, stockage.getEmprunts().size());
        assertEquals("Alice", stockage.getEmprunts().get(0).getEmprunteur());
    }

    @Test
    void rendreAugmenteLeStockEtRetireLemprunt() {
        stockage.creerJeu("J1", "Minecraft", "Sandbox", 1);
        stockage.emprunterJeu("Alice", "J1");

        stockage.rendreJeu("Alice", "J1");

        assertEquals(1, stockage.getQuantite("J1"));
        assertEquals(0, stockage.getEmprunts().size());
    }

    @Test
    void memePersonneNePeutPasEmprunterDeuxFoisLeMemeJeu() {
        stockage.creerJeu("J1", "Minecraft", "Sandbox", 2);
        stockage.emprunterJeu("Alice", "J1");

        assertThrows(IllegalStateException.class,
                () -> stockage.emprunterJeu("Alice", "J1"));
    }

    @Test
    void impossibleDemprunterSansStock() {
        stockage.creerJeu("J1", "Minecraft", "Sandbox", 1);
        stockage.emprunterJeu("Alice", "J1");

        assertThrows(IllegalStateException.class,
                () -> stockage.emprunterJeu("Bob", "J1"));
    }

    @Test
    void ajouterEtRetirerStockModifieLaQuantite() {
        stockage.creerJeu("J1", "Minecraft", "Sandbox", 2);

        stockage.ajouterStock("J1", 3);
        assertEquals(5, stockage.getQuantite("J1"));

        stockage.retirerStock("J1", 2);
        assertEquals(3, stockage.getQuantite("J1"));
    }

    @Test
    void supprimerJeuRefuseSiIlEstEmprunte() {
        stockage.creerJeu("J1", "Minecraft", "Sandbox", 1);
        stockage.emprunterJeu("Alice", "J1");

        assertThrows(IllegalStateException.class,
                () -> stockage.supprimerJeu("J1"));
    }

    @Test
    void creerJeuAvecQuantiteNegativeEstRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> stockage.creerJeu("J1", "Minecraft", "Sandbox", -1));
    }
}
