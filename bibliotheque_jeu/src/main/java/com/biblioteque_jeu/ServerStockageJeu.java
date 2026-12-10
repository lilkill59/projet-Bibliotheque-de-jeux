package com.biblioteque_jeu;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import com.biblioteque_jeu.adapters.memoire.StockageJeuMemoire;
import com.biblioteque_jeu.domaine.Jeu;
import com.biblioteque_jeu.ports.InterfaceStockageJeu;

public class ServerStockageJeu {

    private final HttpServer serveur;

    public ServerStockageJeu(int port, InterfaceStockageJeu stockage) throws IOException {
        serveur = HttpServer.create(new InetSocketAddress(port), 0);
        serveur.createContext("/jeux", exchange -> gererJeux(exchange, stockage));
        serveur.createContext("/taille", exchange -> {
            if (!"GET".equals(exchange.getRequestMethod())) {
                repondreJson(exchange, 405, "{\"erreur\":\"Méthode non autorisée\"}");
                return;
            }
            repondreJson(exchange, 200,
                    "{\"taille\":" + stockage.getTaille() + "}");
        });
    }

    public void demarrer() {
        serveur.start();
    }

    public void arreter() {
        serveur.stop(0);
    }

    public static void main(String[] args) throws Exception {
        InterfaceStockageJeu stockage = new StockageJeuMemoire();

        stockage.ajouterJeu(new Jeu("J1", "Minecraft", "Sandbox",
                "Construisez, explorez et survivez dans un monde composé de blocs.",
                "Mojang", 2011, 1, 8, 60));
        stockage.ajouterJeu(new Jeu("J2", "Catan", "Jeu de société",
                "Échangez des ressources et développez vos colonies.",
                "Kosmos", 1995, 3, 4, 90));
        stockage.ajouterJeu(new Jeu("J3", "UNO", "Cartes",
                "Débarrassez-vous de toutes vos cartes avant vos adversaires.",
                "Mattel", 1971, 2, 10, 30));
        stockage.ajouterJeu(new Jeu("J4", "The Legend of Zelda: Breath of the Wild", "Action-aventure",
                "Explorez le royaume d'Hyrule dans une aventure en monde ouvert.",
                "Nintendo", 2017, 1, 1, 80));
        stockage.ajouterJeu(new Jeu("J5", "Hades", "Roguelike",
                "Fuyez les enfers en affrontant les créatures de mythologie grecque.",
                "Supergiant Games", 2020, 1, 1, 50));
        stockage.ajouterJeu(new Jeu("J6", "Stardew Valley", "Simulation",
                "Cultivez une ferme, explorez les mines et tissez des relations.",
                "ConcernedApe", 2016, 1, 4, 120));
        stockage.ajouterJeu(new Jeu("J7", "Super Mario Odyssey", "Plateforme",
                "Voyagez à travers différents royaumes pour sauver la princesse.",
                "Nintendo", 2017, 1, 2, 40));
        stockage.ajouterJeu(new Jeu("J8", "Among Us", "Social Deduction",
                "Imposteur.",
                "Nintendo", 2017, 3, 8, 40));

        ServerStockageJeu serveur = new ServerStockageJeu(8081, stockage);
        serveur.demarrer();

        System.out.println("Serveur des jeux démarré sur http://127.0.0.1:8081");
        System.out.println("GET    /jeux");
        System.out.println("GET    /taille");
        System.out.println("POST   /jeux?id=J8&nom=Nom&type=Type");
        System.out.println("DELETE /jeux?id=J8");

        Runtime.getRuntime().addShutdownHook(new Thread(serveur::arreter));
        Thread.currentThread().join();
    }

    private void gererJeux(HttpExchange exchange, InterfaceStockageJeu stockage)
            throws IOException {
        if ("GET".equals(exchange.getRequestMethod())) {
            repondreJson(exchange, 200, jeuxEnJson(stockage));
            return;
        }

        if ("POST".equals(exchange.getRequestMethod())) {
            String id = parametre(exchange, "id");
            String nom = parametre(exchange, "nom");
            String type = parametre(exchange, "type");

            try {
                if (id == null || id.isBlank() || nom == null || nom.isBlank()
                        || type == null || type.isBlank()) {
                    throw new IllegalArgumentException("Les paramètres id, nom et type sont requis");
                }
                String description = parametreAvecDefaut(exchange, "description", "Aucune description disponible");
                String editeur = parametreAvecDefaut(exchange, "editeur", "Inconnu");
                int annee = parametreEntier(exchange, "annee", 0);
                int joueursMin = parametreEntier(exchange, "joueursMin", 1);
                int joueursMax = parametreEntier(exchange, "joueursMax", joueursMin);
                int dureeMinutes = parametreEntier(exchange, "dureeMinutes", 0);

                Jeu jeu = new Jeu(id, nom, type, description, editeur,
                        annee, joueursMin, joueursMax, dureeMinutes);
                stockage.ajouterJeu(jeu);
                repondreJson(exchange, 201,
                        "{\"id\":\"" + echapperJson(id)
                        + "\",\"message\":\"Jeu créé\"}");
            } catch (IllegalArgumentException e) {
                repondreJson(exchange, 400,
                        "{\"erreur\":\"" + echapperJson(e.getMessage()) + "\"}");
            }
            return;
        }

        if ("DELETE".equals(exchange.getRequestMethod())) {
            String id = parametre(exchange, "id");
            if (stockage.supprimerJeuParId(id)) {
                repondreJson(exchange, 200, "{\"message\":\"Jeu supprimé\"}");
            } else {
                repondreJson(exchange, 404, "{\"erreur\":\"Jeu introuvable\"}");
            }
            return;
        }

        repondreJson(exchange, 405, "{\"erreur\":\"Méthode non autorisée\"}");
    }

    private String jeuxEnJson(InterfaceStockageJeu stockage) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < stockage.getTaille(); i++) {
            if (i > 0) {
                json.append(',');
            }
            Jeu jeu = stockage.getJeu(i);
            json.append("{\"id\":\"").append(echapperJson(jeu.getId()))
                .append("\",\"nom\":\"").append(echapperJson(jeu.getNom()))
                .append("\",\"type\":\"").append(echapperJson(jeu.getType()))
                .append("\",\"description\":\"").append(echapperJson(jeu.getDescription()))
                .append("\",\"editeur\":\"").append(echapperJson(jeu.getEditeur()))
                .append("\",\"annee\":").append(jeu.getAnnee())
                .append(",\"joueursMin\":").append(jeu.getJoueursMin())
                .append(",\"joueursMax\":").append(jeu.getJoueursMax())
                .append(",\"dureeMinutes\":").append(jeu.getDureeMinutes())
                .append("}");
        }
        return json.append(']').toString();
    }

    private String parametre(HttpExchange exchange, String nom) {
        String query = exchange.getRequestURI().getRawQuery();
        if (query == null) {
            return null;
        }
        for (String paire : query.split("&")) {
            String[] parties = paire.split("=", 2);
            if (parties.length == 2 && nom.equals(parties[0])) {
                return URLDecoder.decode(parties[1], StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private String echapperJson(String texte) {
        if (texte == null) {
            return "";
        }
        return texte.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r");
    }

    private void repondreJson(HttpExchange exchange, int statut, String contenu)
            throws IOException {
        byte[] corps = contenu.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(statut, corps.length);
        exchange.getResponseBody().write(corps);
        exchange.close();
    }

    private String parametreAvecDefaut(HttpExchange exchange, String nom, String defaut) {
        String valeur = parametre(exchange, nom);
        return valeur == null || valeur.isBlank() ? defaut : valeur;
    }

    private int parametreEntier(HttpExchange exchange, String nom, int defaut) {
        String valeur = parametre(exchange, nom);
        if (valeur == null || valeur.isBlank()) {
            return defaut;
        }
        try {
            return Integer.parseInt(valeur);
        } catch (NumberFormatException e) {
            return defaut;
        }
    }
}