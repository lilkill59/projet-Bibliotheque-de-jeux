package com.biblioteque_jeu.adapters.web;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.biblioteque_jeu.domaine.Emprunt;
import com.biblioteque_jeu.domaine.Jeu;
import com.biblioteque_jeu.domaine.JeuStocke;
import com.biblioteque_jeu.ports.InterfaceStockageBibliotheque;

public class ClientStockageBibliotheque implements InterfaceStockageBibliotheque {

    private final String baseUrl;
    private final HttpClient client = HttpClient.newHttpClient();

    public ClientStockageBibliotheque(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    @Override public Jeu creerJeu(String id, String nom, String type, int quantite) {
        envoyer("POST", "/gestion-stock?action=creer&id=" + enc(id)
                + "&nom=" + enc(nom) + "&type=" + enc(type) + "&quantite=" + quantite);
        return new Jeu(id, nom, type);
    }

    @Override public void emprunterJeu(String emprunteur, String idJeu) {
        envoyer("POST", "/emprunts?emprunteur=" + enc(emprunteur) + "&idJeu=" + enc(idJeu));
    }

    @Override public void rendreJeu(String emprunteur, String idJeu) {
        envoyer("DELETE", "/emprunts?emprunteur=" + enc(emprunteur) + "&idJeu=" + enc(idJeu));
    }

    @Override public List<JeuStocke> getJeuxBibliotheque() {
        List<JeuStocke> resultat = new ArrayList<>();
        Matcher matcher = Pattern.compile("\\{\\\"id\\\":\\\"([^\\\"]+)\\\",\\\"quantite\\\":([0-9]+)\\}")
                .matcher(lire("/bibliotheque"));
        while (matcher.find()) resultat.add(new JeuStocke(matcher.group(1), Integer.parseInt(matcher.group(2))));
        return resultat;
    }

    @Override public List<Jeu> getJeuxDisponibles() {
        List<Jeu> resultat = new ArrayList<>();
        for (JeuStocke jeu : getJeuxBibliotheque()) resultat.add(new Jeu(jeu.getId(), jeu.getId(), ""));
        return resultat;
    }

    @Override public List<Emprunt> getEmprunts() {
        List<Emprunt> resultat = new ArrayList<>();
        Matcher matcher = Pattern.compile("\\{\\\"emprunteur\\\":\\\"([^\\\"]+)\\\",\\\"idJeu\\\":\\\"([^\\\"]+)\\\"\\}")
                .matcher(lire("/emprunts"));
        while (matcher.find()) resultat.add(new Emprunt(matcher.group(1), matcher.group(2)));
        return resultat;
    }

    @Override public int getQuantite(String idJeu) {
        for (JeuStocke jeu : getJeuxBibliotheque()) if (jeu.getId().equals(idJeu)) return jeu.getQuantite();
        return 0;
    }

    @Override public void ajouterStock(String idJeu, int quantite) {
        envoyer("POST", "/gestion-stock?action=ajouter&id=" + enc(idJeu) + "&quantite=" + quantite);
    }

    @Override public void retirerStock(String idJeu, int quantite) {
        envoyer("POST", "/gestion-stock?action=retirer&id=" + enc(idJeu) + "&quantite=" + quantite);
    }

    @Override public void supprimerJeu(String idJeu) {
        envoyer("POST", "/gestion-stock?action=supprimer&id=" + enc(idJeu));
    }

    private String lire(String chemin) {
        try {
            HttpRequest requete = HttpRequest.newBuilder().uri(URI.create(baseUrl + chemin)).GET().build();
            HttpResponse<String> reponse = client.send(requete, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return reponse.body();
        } catch (Exception e) {
            throw new IllegalStateException("Serveur de stockage indisponible", e);
        }
    }

    private void envoyer(String methode, String chemin) {
        try {
            HttpRequest.Builder constructeur = HttpRequest.newBuilder().uri(URI.create(baseUrl + chemin));
            HttpRequest requete = "POST".equals(methode)
                    ? constructeur.POST(HttpRequest.BodyPublishers.noBody()).build()
                    : constructeur.DELETE().build();
            client.send(requete, HttpResponse.BodyHandlers.discarding());
        } catch (Exception e) {
            throw new IllegalStateException("Serveur de stockage indisponible", e);
        }
    }

    private String enc(String texte) {
        return URLEncoder.encode(texte == null ? "" : texte, StandardCharsets.UTF_8);
    }
}
