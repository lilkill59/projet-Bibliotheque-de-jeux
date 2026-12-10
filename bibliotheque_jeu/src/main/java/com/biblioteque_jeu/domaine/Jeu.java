package com.biblioteque_jeu.domaine;

public class Jeu {

    private final String id;
    private final String nom;
    private final String type;
    private final String description;
    private final String editeur;
    private final int annee;
    private final int joueursMin;
    private final int joueursMax;
    private final int dureeMinutes;

    public Jeu(String id, String nom, String type) {
        this(id, nom, type, "Aucune description disponible", "Inconnu", 0, 1, 1, 0);
    }

    public Jeu(String nom, String type) {
        this(nom, nom, type);
    }

    public Jeu(String id, String nom, String type, String description, String editeur,
               int annee, int joueursMin, int joueursMax, int dureeMinutes) {
        this.id = id;
        this.nom = nom;
        this.type = type;
        this.description = description;
        this.editeur = editeur;
        this.annee = annee;
        this.joueursMin = joueursMin;
        this.joueursMax = joueursMax;
        this.dureeMinutes = dureeMinutes;
    }

    public String getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public String getEditeur() {
        return editeur;
    }

    public int getAnnee() {
        return annee;
    }

    public int getJoueursMin() {
        return joueursMin;
    }

    public int getJoueursMax() {
        return joueursMax;
    }

    public int getDureeMinutes() {
        return dureeMinutes;
    }
}
