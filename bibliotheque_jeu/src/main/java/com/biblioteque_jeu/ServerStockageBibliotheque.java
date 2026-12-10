package com.biblioteque_jeu;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import com.biblioteque_jeu.adapters.memoire.StockageBibliothequeMemoire;
import com.biblioteque_jeu.domaine.Emprunt;
import com.biblioteque_jeu.domaine.Jeu;
import com.biblioteque_jeu.domaine.JeuStocke;
import com.biblioteque_jeu.ports.InterfaceStockageBibliotheque;

public class ServerStockageBibliotheque {

    private final HttpServer serveur;

    public ServerStockageBibliotheque(int port, InterfaceStockageBibliotheque stockage)
            throws IOException {
        serveur = HttpServer.create(new InetSocketAddress(port), 0);
        serveur.createContext("/bibliotheque", exchange -> gererBibliotheque(exchange, stockage));
        serveur.createContext("/emprunts", exchange -> gererEmprunts(exchange, stockage));
        serveur.createContext("/gestion-stock", exchange -> gererGestion(exchange, stockage));
    }

    public void demarrer() {
        serveur.start();
    }

    public void arreter() {
        serveur.stop(0);
    }

    public static void main(String[] args) throws Exception {
        InterfaceStockageBibliotheque stockage = new StockageBibliothequeMemoire();

        stockage.creerJeu("J1", "Minecraft", "Sandbox", 3);
        stockage.creerJeu("J2", "Catan", "Jeu de société", 2);
        stockage.creerJeu("J3", "UNO", "Cartes", 4);
        stockage.creerJeu("J4", "The Legend of Zelda: Breath of the Wild", "Action-aventure", 1);
        stockage.creerJeu("J5", "Hades", "Roguelike", 2);
        stockage.creerJeu("J6", "Stardew Valley", "Simulation", 3);
        stockage.creerJeu("J7", "Celeste", "Plateforme", 2);
        stockage.creerJeu("J8", "Among Us", "Social Deduction", 4);

        ServerStockageBibliotheque serveur = new ServerStockageBibliotheque(8083, stockage);
        serveur.demarrer();

        System.out.println("Stockage bibliothèque démarré sur http://127.0.0.1:8083");
        Runtime.getRuntime().addShutdownHook(new Thread(serveur::arreter));
        Thread.currentThread().join();
    }

    private void gererBibliotheque(HttpExchange exchange,
                                   InterfaceStockageBibliotheque stockage) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            repondreJson(exchange, 405, "{\"erreur\":\"Méthode non autorisée\"}");
            return;
        }
        repondreJson(exchange, 200, stockEnJson(stockage));
    }

    private void gererEmprunts(HttpExchange exchange,
                               InterfaceStockageBibliotheque stockage) throws IOException {
        if ("GET".equals(exchange.getRequestMethod())) {
            repondreJson(exchange, 200, empruntsEnJson(stockage));
            return;
        }

        String emprunteur = parametre(exchange, "emprunteur");
        String idJeu = parametre(exchange, "idJeu");

        try {
            if ("POST".equals(exchange.getRequestMethod())) {
                stockage.emprunterJeu(emprunteur, idJeu);
                repondreJson(exchange, 201, "{\"message\":\"Jeu emprunté\"}");
            } else if ("DELETE".equals(exchange.getRequestMethod())) {
                stockage.rendreJeu(emprunteur, idJeu);
                repondreJson(exchange, 200, "{\"message\":\"Jeu rendu\"}");
            } else {
                repondreJson(exchange, 405, "{\"erreur\":\"Méthode non autorisée\"}");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            repondreJson(exchange, 400,
                    "{\"erreur\":\"" + echapperJson(e.getMessage()) + "\"}");
        }
    }

    private void gererGestion(HttpExchange exchange,
                              InterfaceStockageBibliotheque stockage) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            repondreJson(exchange, 405, "{\"erreur\":\"Méthode non autorisée\"}");
            return;
        }

        String action = parametre(exchange, "action");
        String id = parametre(exchange, "id");

        try {
            if ("creer".equals(action) || "modifier".equals(action)) {
                String nom = parametreAvecDefaut(exchange, "nom", "");
                String type = parametreAvecDefaut(exchange, "type", "");
                int quantite = parametreEntier(exchange, "quantite", 0);
                stockage.creerJeu(id, nom, type, quantite);
                repondreJson(exchange, "modifier".equals(action) ? 200 : 201,
                        "{\"message\":\"Jeu enregistré\"}");
            } else if ("ajouter".equals(action)) {
                stockage.ajouterStock(id, parametreEntier(exchange, "quantite", 1));
                repondreJson(exchange, 200, "{\"message\":\"Stock augmenté\"}");
            } else if ("retirer".equals(action)) {
                stockage.retirerStock(id, parametreEntier(exchange, "quantite", 1));
                repondreJson(exchange, 200, "{\"message\":\"Stock réduit\"}");
            } else if ("supprimer".equals(action)) {
                stockage.supprimerJeu(id);
                repondreJson(exchange, 200, "{\"message\":\"Jeu supprimé\"}");
            } else {
                repondreJson(exchange, 400, "{\"erreur\":\"Action inconnue\"}");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            repondreJson(exchange, 400,
                    "{\"erreur\":\"" + echapperJson(e.getMessage()) + "\"}");
        }
    }

    private String stockEnJson(InterfaceStockageBibliotheque stockage) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < stockage.getJeuxBibliotheque().size(); i++) {
            if (i > 0) json.append(',');
            JeuStocke jeu = stockage.getJeuxBibliotheque().get(i);
            json.append("{\"id\":\"").append(echapperJson(jeu.getId()))
                .append("\",\"quantite\":").append(jeu.getQuantite()).append('}');
        }
        return json.append(']').toString();
    }

    private String empruntsEnJson(InterfaceStockageBibliotheque stockage) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < stockage.getEmprunts().size(); i++) {
            if (i > 0) json.append(',');
            Emprunt emprunt = stockage.getEmprunts().get(i);
            json.append("{\"emprunteur\":\"").append(echapperJson(emprunt.getEmprunteur()))
                .append("\",\"idJeu\":\"").append(echapperJson(emprunt.getIdJeu())).append("\"}");
        }
        return json.append(']').toString();
    }

    private String parametre(HttpExchange exchange, String nom) {
        String query = exchange.getRequestURI().getRawQuery();
        if (query == null) return null;
        for (String paire : query.split("&")) {
            String[] parties = paire.split("=", 2);
            if (parties.length == 2 && nom.equals(parties[0])) {
                return URLDecoder.decode(parties[1], StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private String parametreAvecDefaut(HttpExchange exchange, String nom, String defaut) {
        String valeur = parametre(exchange, nom);
        return valeur == null || valeur.isBlank() ? defaut : valeur;
    }

    private int parametreEntier(HttpExchange exchange, String nom, int defaut) {
        String valeur = parametre(exchange, nom);
        if (valeur == null || valeur.isBlank()) return defaut;
        try {
            return Integer.parseInt(valeur);
        } catch (NumberFormatException e) {
            return defaut;
        }
    }

    private String echapperJson(String texte) {
        if (texte == null) return "";
        return texte.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r");
    }

    private void repondreJson(HttpExchange exchange, int statut, String contenu) throws IOException {
        byte[] corps = contenu.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statut, corps.length);
        exchange.getResponseBody().write(corps);
        exchange.close();
    }
}
