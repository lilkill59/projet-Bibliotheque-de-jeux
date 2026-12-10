package com.biblioteque_jeu;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import com.biblioteque_jeu.adapters.web.ClientStockageBibliotheque;
import com.biblioteque_jeu.domaine.Emprunt;
import com.biblioteque_jeu.domaine.JeuStocke;
import com.biblioteque_jeu.ports.InterfaceStockageBibliotheque;

public class ServerHttpBibliotheque {

    private final HttpServer serveur;

    public ServerHttpBibliotheque(int port, InterfaceStockageBibliotheque stockage)
            throws IOException {
        serveur = HttpServer.create(new InetSocketAddress(port), 0);
        serveur.createContext("/", exchange -> gererPage(exchange));
        serveur.createContext("/bibliotheque", exchange -> gererGetListe(exchange, stockage));
        serveur.createContext("/emprunts", exchange -> gererEmprunts(exchange, stockage));
        serveur.createContext("/gestion", exchange -> gererPageGestion(exchange));
        serveur.createContext("/gestion-stock", exchange -> gererGestionStock(exchange, stockage));
        serveur.createContext("/catalogue", exchange -> gererCatalogue(exchange));
        serveur.createContext("/jeu", exchange -> gererPageJeu(exchange, stockage));
    }

    public void demarrer() {
        serveur.start();
    }

    public void arreter() {
        serveur.stop(0);
    }

    public static void main(String[] args) throws Exception {
        InterfaceStockageBibliotheque stockage = new ClientStockageBibliotheque("http://127.0.0.1:8083");
        stockage.creerJeu("J1", "Minecraft", "Sandbox", 3);
        stockage.creerJeu("J2", "Catan", "Jeu de société", 2);
        stockage.creerJeu("J3", "UNO", "Cartes", 4);
        stockage.creerJeu("J4", "The Legend of Zelda: Breath of the Wild", "Action-aventure", 1);
        stockage.creerJeu("J5", "Hades", "Roguelike", 2);
        stockage.creerJeu("J6", "Stardew Valley", "Simulation", 3);
        stockage.creerJeu("J7", "Celeste", "Plateforme", 2);
        stockage.creerJeu("J8", "Among Us", "Social Deduction", 4);

        ServerHttpBibliotheque serveurHttp = new ServerHttpBibliotheque(8080, stockage);
        serveurHttp.synchroniserJeu("POST", "J1", "Minecraft", "Sandbox");
        serveurHttp.synchroniserJeu("POST", "J2", "Catan", "Jeu de société");
        serveurHttp.synchroniserJeu("POST", "J3", "UNO", "Cartes");
        serveurHttp.synchroniserJeu("POST", "J4", "The Legend of Zelda: Breath of the Wild", "Action-aventure");
        serveurHttp.synchroniserJeu("POST", "J5", "Hades", "Roguelike");
        serveurHttp.synchroniserJeu("POST", "J6", "Stardew Valley", "Simulation");
        serveurHttp.synchroniserJeu("POST", "J7", "Celeste", "Plateforme");
        serveurHttp.synchroniserJeu("POST", "J8", "Among Us", "Social Deduction");
        serveurHttp.demarrer();

        System.out.println("Interface disponible sur http://localhost:8080");
        Runtime.getRuntime().addShutdownHook(new Thread(serveurHttp::arreter));
        Thread.currentThread().join();
    }

    private void gererPage(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())
                || !"/".equals(exchange.getRequestURI().getPath())) {
            repondreHtml(exchange, 404, "Page introuvable");
            return;
        }

        String page = """
            <!DOCTYPE html>
            <html lang="fr">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>Bibliothèque de jeux</title>
                <style>
                    :root { color-scheme: dark; }
                    * { box-sizing: border-box; }
                    body { margin: 0; font-family: system-ui, sans-serif; background: #101827; color: #f7f8fc; }
                    main { max-width: 1000px; margin: auto; padding: 32px 20px; }
                    .grille { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 16px; }
                    .jeu { background: #1d293d; border: 1px solid #34435b; border-radius: 12px; padding: 18px; }
                    .jeu h2 { margin: 0 0 8px; }
                    .stock { color: #70d6a5; font-weight: 700; }
                    input, button { width: 100%; font: inherit; }
                    input { margin-top: 6px; padding: 10px; border: 1px solid #596984; border-radius: 8px; background: #111827; color: white; }
                    button { margin-top: 12px; padding: 10px; border: 0; border-radius: 8px; cursor: pointer; background: #4f46e5; color: white; font-weight: 700; }
                    button:disabled { background: #4b5563; cursor: not-allowed; }
                    .erreur { color: #ff8d8d; }
                    table { width: 100%; border-collapse: collapse; margin-top: 12px; }
                    th, td { padding: 10px; border-bottom: 1px solid #34435b; text-align: left; }
                </style>
            </head>
            <body>
                <main>
                    <h1>🎲 Stock de la bibliothèque</h1>
                    <p><a href="/gestion" style="color:#9db4ff">Gérer le stock</a></p>
                    <p id="message"></p>
                    <section id="jeux" class="grille"></section>
                    <section>
                        <h2>Emprunts en cours</h2>
                        <table>
                            <thead><tr><th>Emprunteur</th><th>Jeu</th><th>Action</th></tr></thead>
                            <tbody id="emprunts"></tbody>
                        </table>
                    </section>
                </main>
                <script>
                    let catalogueJeux = [];

                    async function charger() {
                        const [stockResponse, empruntsResponse, jeuxResponse] = await Promise.all([
                            fetch('/bibliotheque'),
                            fetch('/emprunts'),
                            fetch('/catalogue').catch(() => null)
                        ]);

                        const stock = await stockResponse.json();
                        const emprunts = await empruntsResponse.json();
                        let catalogue = [];
                        if (jeuxResponse) {
                            try { catalogue = await jeuxResponse.json(); } catch (e) { catalogue = []; }
                        }
                        const noms = new Map(catalogue.map(jeu => [jeu.id, jeu]));

                        document.getElementById('jeux').innerHTML = stock.map(entree => {
                            const jeu = noms.get(entree.id);
                            const nom = jeu ? jeu.nom : entree.id;
                            const type = jeu ? jeu.type : 'Informations non disponibles';
                            return `<article class="jeu" style="cursor:pointer" onclick="ouvrirJeu('${echapper(entree.id)}')">
                                <h2>${echapper(nom)}</h2>
                                <p>${echapper(type)}</p>
                                <p>Identifiant : <strong>${echapper(entree.id)}</strong></p>
                                <p class="stock">Stock : ${entree.quantite}</p>
                                <input id="emprunteur-${echapper(entree.id)}" placeholder="Nom de l'emprunteur">
                                <button ${entree.quantite <= 0 ? 'disabled' : ''}
                                    onclick="event.stopPropagation(); emprunter('${echapper(entree.id)}')">Emprunter</button>
                            </article>`;
                        }).join('');

                        document.getElementById('emprunts').innerHTML = emprunts.map(emprunt => `
                            <tr>
                                <td>${echapper(emprunteur.emprunteur)}</td>
                                <td>${echapper(emprunt.idJeu)}</td>
                                <td><button onclick="rendre('${echapper(emprunteur.emprunteur)}','${echapper(emprunt.idJeu)}')">Rendre</button></td>
                            </tr>`).join('');
                    }

                    async function emprunter(idJeu) {
                        const nom = document.getElementById('emprunteur-' + idJeu).value;
                        await envoyer('/emprunts?emprunteur=' + encodeURIComponent(nom) + '&idJeu=' + encodeURIComponent(idJeu), 'POST');
                        await charger();
                    }

                    async function rendre(emprunteur, idJeu) {
                        await envoyer('/emprunteurs?emprunteur=' + encodeURIComponent(emprunteur) + '&idJeu=' + encodeURIComponent(idJeu), 'DELETE');
                        await charger();
                    }

                    async function envoyer(url, methode) {
                        const response = await fetch(url, { method: methode });
                        const texte = await response.text();
                        let resultat;
                        try {
                            resultat = JSON.parse(texte);
                        } catch (e) {
                            resultat = { erreur: 'Réponse invalide du serveur (' + response.status + ')' };
                        }
                        afficherMessage(resultat.erreur || resultat.message || '', Boolean(resultat.erreur));
                        return resultat;
                    }

                    function afficherMessage(message, erreur = false) {
                        const element = document.getElementById('message');
                        element.textContent = message;
                        element.className = erreur ? 'erreur' : '';
                    }

                    function echapper(texte) {
                        const element = document.createElement('span');
                        element.textContent = texte == null ? '' : texte;
                        return element.innerHTML;
                    }

                    function ouvrirJeu(idJeu) {
                        window.location.href = '/jeu?id=' + encodeURIComponent(idJeu);
                    }

                    charger();
                </script>
            </body>
            </html>
            """;
        repondreHtml(exchange, 200, page);
    }

    private void gererPageGestion(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())
                || !"/gestion".equals(exchange.getRequestURI().getPath())) {
            repondreHtml(exchange, 404, "Page introuvable");
            return;
        }

        String page = """
            <!DOCTYPE html>
            <html lang="fr">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>Gestion de la bibliothèque</title>
                <style>
                    :root { color-scheme: dark; }
                    * { box-sizing: border-box; }
                    body { margin: 0; font-family: system-ui, sans-serif; background: #101827; color: #f7f8fc; }
                    main { max-width: 1000px; margin: auto; padding: 32px 20px; }
                    h1, h2 { margin: 0 0 16px; }
                    table { width: 100%; border-collapse: collapse; margin-top: 12px; }
                    th, td { padding: 10px; border-bottom: 1px solid #34435b; text-align: left; }
                    input, button { width: 100%; font: inherit; }
                    input { margin-top: 6px; padding: 10px; border: 1px solid #596984; border-radius: 8px; background: #111827; color: white; }
                    button { margin-top: 12px; padding: 10px; border: 0; border-radius: 8px; cursor: pointer; background: #4f46e5; color: white; font-weight: 700; }
                    button:disabled { background: #4b5563; cursor: not-allowed; }
                    .erreur { color: #ff8d8d; }
                    textarea { width: 100%; min-height: 90px; resize: vertical; padding: 10px;
                               font: inherit; border: 1px solid #596984; border-radius: 8px;
                               background: #111827; color: white; margin-top: 6px; }
                    .retour { display: inline-block; margin-bottom: 18px; padding: 10px 14px;
                              background: #34435b; color: white; border-radius: 8px;
                              text-decoration: none; font-weight: 700; }
                </style>
            </head>
            <body>
                <main>
                    <a class="retour" href="/">← Retour à la page principale</a>
                    <h1>🎮 Gestion de la bibliothèque</h1>
                    <p id="message"></p>
                    <section>
                        <h2>Ajouter ou modifier un jeu</h2>
                        <input id="idJeu" placeholder="Identifiant du jeu">
                        <input id="nomJeu" placeholder="Nom du jeu">
                        <input id="typeJeu" placeholder="Type de jeu">
                        <textarea id="descriptionJeu" placeholder="Description du jeu"></textarea>
                        <input id="editeurJeu" placeholder="Éditeur">
                        <input id="anneeJeu" type="number" min="0" placeholder="Année">
                        <input id="joueursMinJeu" type="number" min="1" value="1" placeholder="Joueurs minimum">
                        <input id="joueursMaxJeu" type="number" min="1" value="1" placeholder="Joueurs maximum">
                        <input id="dureeJeu" type="number" min="0" placeholder="Durée en minutes">
                        <input id="quantiteJeu" type="number" placeholder="Quantité en stock" min="0">
                        <button onclick="modifierJeu()">Enregistrer</button>
                        <button onclick="nouveauJeu()" style="background:#34435b">Nouveau jeu</button>
                    </section>
                    <section>
                        <h2>Liste des jeux</h2>
                        <table>
                            <thead><tr><th>Identifiant</th><th>Nom</th><th>Type</th><th>Stock</th><th>Action</th></tr></thead>
                            <tbody id="listeJeux"></tbody>
                        </table>
                    </section>
                </main>
                <script>
                    let catalogueJeux = [];
                    let modificationEnCours = false;

                    async function chargerGestion() {
                        const [stockResponse, jeuxResponse] = await Promise.all([
                            fetch('/bibliotheque'),
                            fetch('/catalogue').catch(() => null)
                        ]);
                        const stock = await stockResponse.json();
                        let jeux = [];
                        if (jeuxResponse) {
                            try { jeux = await jeuxResponse.json(); } catch (e) { jeux = []; }
                        }
                        const noms = new Map(jeux.map(jeu => [jeu.id, jeu]));

                        document.getElementById('listeJeux').innerHTML = stock.map(entree => {
                            const jeu = noms.get(entree.id);
                            return `<tr style="cursor:pointer" onclick="selectionnerJeu('${echapper(entree.id)}')">
                                <td>${echapper(entree.id)}</td>
                                <td>${echapper(jeu ? jeu.nom : entree.id)}</td>
                                <td>${echapper(jeu ? jeu.type : '')}</td>
                                <td>${entree.quantite}</td>
                                <td>
                                    <input id="gestion-${echapper(entree.id)}" type="number" min="1" value="1">
                                    <button onclick="event.stopPropagation(); modifierStock('${echapper(entree.id)}','ajouter')">Ajouter</button>
                                    <button onclick="event.stopPropagation(); modifierStock('${echapper(entree.id)}','retirer')">Retirer</button>
                                    <button onclick="event.stopPropagation(); supprimerJeu('${echapper(entree.id)}')">Supprimer</button>
                                </td>
                            </tr>`;
                        }).join('');
                        catalogueJeux = jeux;
                    }

                    async function modifierJeu() {
                        const id = document.getElementById('idJeu').value;
                        const nom = document.getElementById('nomJeu').value;
                        const type = document.getElementById('typeJeu').value;
                        const description = document.getElementById('descriptionJeu').value;
                        const editeur = document.getElementById('editeurJeu').value;
                        const annee = document.getElementById('anneeJeu').value;
                        const joueursMin = document.getElementById('joueursMinJeu').value;
                        const joueursMax = document.getElementById('joueursMaxJeu').value;
                        const duree = document.getElementById('dureeJeu').value;
                        const quantite = document.getElementById('quantiteJeu').value;

                        if (!id || !nom || !type || quantite === '') {
                            afficherMessage('Tous les champs doivent être remplis', true);
                            return;
                        }

                        const action = modificationEnCours ? 'modifier' : 'creer';
                        await envoyer('/gestion-stock?action=' + action + '&id=' + encodeURIComponent(id)
                            + '&nom=' + encodeURIComponent(nom) + '&type=' + encodeURIComponent(type)
                            + '&description=' + encodeURIComponent(description) + '&editeur=' + encodeURIComponent(editeur)
                            + '&annee=' + encodeURIComponent(annee) + '&joueursMin=' + encodeURIComponent(joueursMin)
                            + '&joueursMax=' + encodeURIComponent(joueursMax) + '&dureeMinutes=' + encodeURIComponent(duree)
                            + '&quantite=' + encodeURIComponent(quantite), 'POST');
                        await chargerGestion();
                        nouveauJeu();
                    }

                    async function modifierStock(idJeu, action) {
                        const quantite = document.getElementById('gestion-' + idJeu).value;
                        await envoyer('/gestion-stock?action=' + action + '&id=' + encodeURIComponent(idJeu)
                            + '&quantite=' + encodeURIComponent(quantite), 'POST');
                        await chargerGestion();
                    }

                    async function supprimerJeu(idJeu) {
                        await envoyer('/gestion-stock?action=supprimer&id=' + encodeURIComponent(idJeu), 'POST');
                        await chargerGestion();
                    }

                    async function envoyer(url, methode) {
                        const response = await fetch(url, { method: methode });
                        const texte = await response.text();
                        let resultat;
                        try {
                            resultat = JSON.parse(texte);
                        } catch (e) {
                            resultat = { erreur: 'Réponse invalide du serveur (' + response.status + ')' };
                        }
                        afficherMessage(resultat.erreur || resultat.message || '', Boolean(resultat.erreur));
                        return resultat;
                    }

                    function afficherMessage(message, erreur = false) {
                        const element = document.getElementById('message');
                        element.textContent = message;
                        element.className = erreur ? 'erreur' : '';
                    }

                    function echapper(texte) {
                        const element = document.createElement('span');
                        element.textContent = texte == null ? '' : texte;
                        return element.innerHTML;
                    }

                    async function selectionnerJeu(idJeu) {
                        const jeu = catalogueJeux.find(entree => entree.id === idJeu);
                        const stockResponse = await fetch('/bibliotheque');
                        const stock = await stockResponse.json();
                        const entreeStock = stock.find(entree => entree.id === idJeu);

                        document.getElementById('idJeu').value = idJeu;
                        document.getElementById('idJeu').disabled = true;
                        document.getElementById('nomJeu').value = jeu ? jeu.nom : '';
                        document.getElementById('typeJeu').value = jeu ? jeu.type : '';
                        document.getElementById('descriptionJeu').value = jeu ? (jeu.description || '') : '';
                        document.getElementById('editeurJeu').value = jeu ? (jeu.editeur || '') : '';
                        document.getElementById('anneeJeu').value = jeu && jeu.annee ? jeu.annee : '';
                        document.getElementById('joueursMinJeu').value = jeu && jeu.joueursMin ? jeu.joueursMin : 1;
                        document.getElementById('joueursMaxJeu').value = jeu && jeu.joueursMax ? jeu.joueursMax : 1;
                        document.getElementById('dureeJeu').value = jeu && jeu.dureeMinutes ? jeu.dureeMinutes : '';
                        document.getElementById('quantiteJeu').value = entreeStock ? entreeStock.quantite : 0;
                        afficherMessage('Jeu sélectionné : ' + idJeu);
                        modificationEnCours = true;
                        document.getElementById('idJeu').disabled = true;
                    }

                    function nouveauJeu() {
                        document.getElementById('idJeu').value = '';
                        document.getElementById('idJeu').disabled = false;
                        document.getElementById('nomJeu').value = '';
                        document.getElementById('typeJeu').value = '';
                        document.getElementById('descriptionJeu').value = '';
                        document.getElementById('editeurJeu').value = '';
                        document.getElementById('anneeJeu').value = '';
                        document.getElementById('joueursMinJeu').value = 1;
                        document.getElementById('joueursMaxJeu').value = 1;
                        document.getElementById('dureeJeu').value = '';
                        document.getElementById('quantiteJeu').value = 0;
                        document.getElementById('message').textContent = '';
                        modificationEnCours = false;
                    }

                    chargerGestion();
                </script>
            </body>
            </html>
            """;
        repondreHtml(exchange, 200, page);
    }

    private void gererPageJeu(HttpExchange exchange,
                             InterfaceStockageBibliotheque stockage) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            repondreHtml(exchange, 405, "Méthode non autorisée");
            return;
        }

        String page = """
            <!DOCTYPE html>
            <html lang="fr">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>Détail du jeu</title>
                <style>
                    :root { color-scheme: dark; }
                    * { box-sizing: border-box; }
                    body { margin: 0; min-height: 100vh; display: grid; place-items: center;
                           font-family: system-ui, sans-serif; background: #101827; color: #f7f8fc; }
                    main { width: min(680px, calc(100% - 32px)); background: #1d293d;
                           border: 1px solid #34435b; border-radius: 16px; padding: 28px; }
                    .retour { color: #9db4ff; text-decoration: none; }
                    dl { display: grid; grid-template-columns: 180px 1fr; gap: 10px; }
                    dt { color: #aeb8cb; }
                    dd { margin: 0; font-weight: 700; }
                    input, button { width: 100%; font: inherit; padding: 12px; border-radius: 8px; }
                    input { margin: 16px 0 8px; border: 1px solid #596984; background: #111827; color: white; }
                    button { border: 0; background: #4f46e5; color: white; font-weight: 700; cursor: pointer; }
                    button:disabled { background: #4b5563; cursor: not-allowed; }
                    .stock { color: #70d6a5; }
                    .erreur { color: #ff8d8d; }
                </style>
            </head>
            <body>
                <main>
                    <a class="retour" href="/">← Retour à la bibliothèque</a>
                    <h1 id="nom">Chargement...</h1>
                    <dl>
                        <dt>Identifiant</dt><dd id="id"></dd>
                        <dt>Type</dt><dd id="type"></dd>
                        <dt>Description</dt><dd id="description"></dd>
                        <dt>Éditeur</dt><dd id="editeur"></dd>
                        <dt>Année</dt><dd id="annee"></dd>
                        <dt>Nombre de joueurs</dt><dd id="joueurs"></dd>
                        <dt>Durée</dt><dd id="duree"></dd>
                        <dt>Stock disponible</dt><dd id="quantite" class="stock"></dd>
                    </dl>
                    <input id="emprunteur" placeholder="Nom de l'emprunteur">
                    <button id="emprunter" onclick="emprunter()">Emprunter</button>
                    <p id="message"></p>
                </main>
                <script>
                    const idJeu = new URLSearchParams(window.location.search).get('id');

                    async function chargerJeu() {
                        const [catalogueResponse, stockResponse] = await Promise.all([
                            fetch('/catalogue'),
                            fetch('/bibliotheque')
                        ]);
                        const catalogue = await catalogueResponse.json();
                        const stock = await stockResponse.json();
                        const jeu = catalogue.find(entree => entree.id === idJeu);
                        const entreeStock = stock.find(entree => entree.id === idJeu);
                        const quantite = entreeStock ? entreeStock.quantite : 0;

                        document.getElementById('nom').textContent = jeu ? jeu.nom : 'Jeu introuvable';
                        document.getElementById('id').textContent = idJeu || '';
                        document.getElementById('type').textContent = jeu ? jeu.type : 'Non disponible';
                        document.getElementById('quantite').textContent = quantite;
                        document.getElementById('emprunter').disabled = quantite <= 0;

                        // Affichage des nouvelles caractéristiques
                        document.getElementById('description').textContent = jeu && jeu.description ? jeu.description : 'Non disponible';
                        document.getElementById('editeur').textContent = jeu && jeu.editeur ? jeu.editeur : 'Inconnu';
                        document.getElementById('annee').textContent = jeu && jeu.annee ? jeu.annee : 'Inconnue';
                        document.getElementById('joueurs').textContent = jeu
                            ? jeu.joueursMin + (jeu.joueursMax > jeu.joueursMin ? ' à ' + jeu.joueursMax : '') + ' joueur(s)'
                            : 'Non disponible';
                        document.getElementById('duree').textContent = jeu && jeu.dureeMinutes
                            ? jeu.dureeMinutes + ' minutes'
                            : 'Non disponible';
                    }

                    async function emprunter() {
                        const emprunteur = document.getElementById('emprunteur').value.trim();
                        const message = document.getElementById('message');
                        if (!emprunteur) {
                            message.textContent = 'Le nom de l’emprunteur est requis';
                            message.className = 'erreur';
                            return;
                        }

                        const response = await fetch('/emprunts?emprunteur=' + encodeURIComponent(emprunteur)
                            + '&idJeu=' + encodeURIComponent(idJeu), { method: 'POST' });
                        const texte = await response.text();
                        let resultat;
                        try { resultat = JSON.parse(texte); }
                        catch (e) { resultat = { erreur: 'Réponse invalide du serveur' }; }

                        message.textContent = resultat.erreur || resultat.message || '';
                        message.className = resultat.erreur ? 'erreur' : '';
                        await chargerJeu();
                    }

                    chargerJeu();
                </script>
            </body>
            </html>
            """;
        repondreHtml(exchange, 200, page);
    }

    private void gererGetListe(HttpExchange exchange,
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
            repondreJson(exchange, 400, "{\"erreur\":\"" + echapperJson(e.getMessage()) + "\"}");
        }
    }

    private void gererGestionStock(HttpExchange exchange,
                                  InterfaceStockageBibliotheque stockage) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            repondreJson(exchange, 405, "{\"erreur\":\"Méthode non autorisée\"}");
            return;
        }

        String action = parametre(exchange, "action");
        String idJeu = parametre(exchange, "id");

        try {
            if ("creer".equals(action)) {
                String nom = parametre(exchange, "nom");
                String type = parametre(exchange, "type");
                int quantite = Integer.parseInt(parametre(exchange, "quantite"));
                String description = parametreAvecDefaut(exchange, "description", "Aucune description disponible");
                String editeur = parametreAvecDefaut(exchange, "editeur", "Inconnu");
                int annee = parametreEntier(exchange, "annee", 0);
                int joueursMin = parametreEntier(exchange, "joueursMin", 1);
                int joueursMax = parametreEntier(exchange, "joueursMax", joueursMin);
                int dureeMinutes = parametreEntier(exchange, "dureeMinutes", 0);

                stockage.creerJeu(idJeu, nom, type, quantite);
                synchroniserJeuComplet("POST", idJeu, nom, type, description,
                        editeur, String.valueOf(annee), String.valueOf(joueursMin),
                        String.valueOf(joueursMax), String.valueOf(dureeMinutes));

                repondreJson(exchange, 201, "{\"message\":\"Jeu ajouté au stock\"}");

            } else if ("ajouter".equals(action)) {
                int quantite = Integer.parseInt(parametre(exchange, "quantite"));
                stockage.ajouterStock(idJeu, quantite);
                repondreJson(exchange, 200, "{\"message\":\"Stock augmenté\"}");

            } else if ("retirer".equals(action)) {
                int quantite = Integer.parseInt(parametre(exchange, "quantite"));
                stockage.retirerStock(idJeu, quantite);
                repondreJson(exchange, 200, "{\"message\":\"Stock réduit\"}");

            } else if ("supprimer".equals(action)) {
                stockage.supprimerJeu(idJeu);
                synchroniserJeu("DELETE", idJeu, null, null);

                repondreJson(exchange, 200, "{\"message\":\"Jeu supprimé\"}");

            } else if ("modifier".equals(action)) {
                String nom = parametreAvecDefaut(exchange, "nom", "");
                String type = parametreAvecDefaut(exchange, "type", "");
                int quantite = parametreEntier(exchange, "quantite", 0);
                String description = parametreAvecDefaut(exchange, "description", "Aucune description disponible");
                String editeur = parametreAvecDefaut(exchange, "editeur", "Inconnu");
                int annee = parametreEntier(exchange, "annee", 0);
                int joueursMin = parametreEntier(exchange, "joueursMin", 1);
                int joueursMax = parametreEntier(exchange, "joueursMax", joueursMin);
                int dureeMinutes = parametreEntier(exchange, "dureeMinutes", 0);

                stockage.creerJeu(idJeu, nom, type, quantite);
                synchroniserJeuComplet("POST", idJeu, nom, type, description,
                        editeur, String.valueOf(annee), String.valueOf(joueursMin),
                        String.valueOf(joueursMax), String.valueOf(dureeMinutes));

                repondreJson(exchange, 200, "{\"message\":\"Jeu modifié\"}");

            } else {
                repondreJson(exchange, 400, "{\"erreur\":\"Action inconnue\"}");
            }
        } catch (IllegalArgumentException | IllegalStateException |
                 NullPointerException e) {
            repondreJson(exchange, 400,
                    "{\"erreur\":\"" + echapperJson(e.getMessage()) + "\"}");
        }
    }

    private void gererCatalogue(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            repondreJson(exchange, 405, "{\"erreur\":\"Méthode non autorisée\"}");
            return;
        }

        try {
            HttpResponse<String> reponse = HttpClient.newHttpClient().send(
                    HttpRequest.newBuilder()
                            .uri(java.net.URI.create("http://127.0.0.1:8081/jeux"))
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            repondreJson(exchange, reponse.statusCode(), reponse.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            repondreJson(exchange, 503, "{\"erreur\":\"Serveur des jeux indisponible\"}");
        } catch (java.net.ConnectException e) {
            repondreJson(exchange, 503, "{\"erreur\":\"Serveur des jeux indisponible\"}");
        } catch (java.io.IOException e) {
            repondreJson(exchange, 503, "{\"erreur\":\"Serveur des jeux indisponible\"}");
        }
    }

    private void synchroniserJeu(String methode, String id, String nom, String type) {
        try {
            String url;
            if ("POST".equals(methode)) {
                url = "http://127.0.0.1:8081/jeux?id="
                        + URLEncoder.encode(id, StandardCharsets.UTF_8)
                        + "&nom=" + URLEncoder.encode(nom, StandardCharsets.UTF_8)
                        + "&type=" + URLEncoder.encode(type, StandardCharsets.UTF_8);
            } else {
                url = "http://127.0.0.1:8081/jeux?id="
                        + URLEncoder.encode(id, StandardCharsets.UTF_8);
            }

            HttpRequest.Builder requete = HttpRequest.newBuilder().uri(java.net.URI.create(url));
            HttpRequest httpRequest = "POST".equals(methode)
                    ? requete.POST(HttpRequest.BodyPublishers.noBody()).build()
                    : requete.DELETE().build();

            HttpClient.newHttpClient().send(httpRequest, HttpResponse.BodyHandlers.discarding());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (java.io.IOException ignored) {
        }
    }

    private void synchroniserJeuComplet(String methode, String id, String nom, String type, String description,
                        String editeur, String annee, String joueursMin, String joueursMax, String dureeMinutes) {
        try {
            String url = "http://127.0.0.1:8081/jeux/complet?id="
                    + URLEncoder.encode(id, StandardCharsets.UTF_8)
                    + "&nom=" + URLEncoder.encode(nom, StandardCharsets.UTF_8)
                    + "&type=" + URLEncoder.encode(type, StandardCharsets.UTF_8)
                    + "&description=" + URLEncoder.encode(description, StandardCharsets.UTF_8)
                    + "&editeur=" + URLEncoder.encode(editeur, StandardCharsets.UTF_8)
                    + "&annee=" + URLEncoder.encode(annee, StandardCharsets.UTF_8)
                    + "&joueursMin=" + URLEncoder.encode(joueursMin, StandardCharsets.UTF_8)
                    + "&joueursMax=" + URLEncoder.encode(joueursMax, StandardCharsets.UTF_8)
                    + "&dureeMinutes=" + URLEncoder.encode(dureeMinutes, StandardCharsets.UTF_8);

            HttpRequest.Builder requete = HttpRequest.newBuilder().uri(java.net.URI.create(url));
            HttpRequest httpRequest = "POST".equals(methode)
                    ? requete.POST(HttpRequest.BodyPublishers.noBody()).build()
                    : requete.DELETE().build();

            HttpClient.newHttpClient().send(httpRequest, HttpResponse.BodyHandlers.discarding());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (java.io.IOException ignored) {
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
        if (valeur == null || valeur.isBlank()) {
            return defaut;
        }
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

    private void repondreHtml(HttpExchange exchange, int statut, String contenu) throws IOException {
        repondre(exchange, statut, "text/html; charset=UTF-8", contenu);
    }

    private void repondreJson(HttpExchange exchange, int statut, String contenu) throws IOException {
        repondre(exchange, statut, "application/json; charset=UTF-8", contenu);
    }

    private void repondre(HttpExchange exchange, int statut, String type, String contenu) throws IOException {
        byte[] corps = contenu.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", type);
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(statut, corps.length);
        exchange.getResponseBody().write(corps);
        exchange.close();
    }
}
