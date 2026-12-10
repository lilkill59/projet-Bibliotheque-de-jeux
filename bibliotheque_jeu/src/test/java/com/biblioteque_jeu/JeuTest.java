package com.biblioteque_jeu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.biblioteque_jeu.domaine.Jeu;

class JeuTest {

    @Test
    void constructeurCompletConserveToutesLesCaracteristiques() {
        Jeu jeu = new Jeu("J1", "Minecraft", "Sandbox",
                "Construisez et explorez", "Mojang", 2011, 1, 8, 60);

        assertEquals("J1", jeu.getId());
        assertEquals("Minecraft", jeu.getNom());
        assertEquals("Sandbox", jeu.getType());
        assertEquals("Construisez et explorez", jeu.getDescription());
        assertEquals("Mojang", jeu.getEditeur());
        assertEquals(2011, jeu.getAnnee());
        assertEquals(1, jeu.getJoueursMin());
        assertEquals(8, jeu.getJoueursMax());
        assertEquals(60, jeu.getDureeMinutes());
    }

    @Test
    void constructeurSimpleUtiliseDesValeursParDefaut() {
        Jeu jeu = new Jeu("J1", "Minecraft", "Sandbox");

        assertEquals("Aucune description disponible", jeu.getDescription());
        assertEquals("Inconnu", jeu.getEditeur());
        assertEquals(0, jeu.getAnnee());
        assertEquals(1, jeu.getJoueursMin());
        assertEquals(1, jeu.getJoueursMax());
        assertEquals(0, jeu.getDureeMinutes());
    }
}
