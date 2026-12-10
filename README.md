# 🎲 Bibliothèque de jeux

Projet de TP en binôme (Java 17 / Maven) : une application web qui gère le catalogue, le stock et les emprunts d'une bibliothèque de jeux. Les données restent **en mémoire** (pas de base de données) et sont perdues à l'arrêt.

## 🧩 Fonctionnalités

- **Catalogue** : liste des jeux avec leurs caractéristiques (nom, type, description, éditeur, année, nombre de joueurs, durée).
- **Stock** : création d'un jeu, ajout et retrait d'exemplaires, suppression d'un jeu.
- **Emprunts** : emprunter et rendre un jeu, consulter les emprunts en cours.
- **Interface web** : page d'accueil (catalogue et emprunts), page de gestion du stock, page de détail d'un jeu.

## 📏 Règles métier

| Règle | État |
| --- | --- |
| Une personne ne peut pas emprunter deux fois le même jeu tant qu'elle ne l'a pas rendu | ✅ implémentée et testée |
| Pas d'emprunt si le stock restant est à 0 | ✅ implémentée et testée |
| Impossible de supprimer un jeu actuellement emprunté | ✅ implémentée et testée |
| Durée d'emprunt limitée à 1 mois, statut « en retard » | ⏳ non implémentée (un emprunt ne porte pas encore de date) |

## 🛠️ Prérequis

- Java 17 ou supérieur
- Maven 3.8 ou supérieur

Aucune autre dépendance : le serveur web repose sur `com.sun.net.httpserver` (JDK), JUnit 5 n'est utilisé que pour les tests.

## 🚀 Démarrage

Toutes les commandes se lancent depuis le dossier `bibliotheque_jeu/`.

```bash
mvn compile
```

L'application est composée de trois processus, à lancer dans cet ordre (un terminal chacun) :

```bash
java -cp target/classes com.biblioteque_jeu.ServerStockageJeu          # fiches détaillées des jeux  → :8081
java -cp target/classes com.biblioteque_jeu.ServerStockageBibliotheque # stock et emprunts           → :8083
java -cp target/classes com.biblioteque_jeu.ServerHttpBibliotheque     # interface web               → :8080
```

Ouvrir ensuite **http://localhost:8080**. Au démarrage, huit jeux d'exemple sont chargés.

| URL | Rôle |
| --- | --- |
| `/` | catalogue et emprunts |
| `/gestion` | gestion du stock |
| `/jeu?id=J1` | détail d'un jeu |

## ✅ Lancer les tests

```bash
mvn test
```

Les tests couvrent les entités du domaine (`JeuTest`) et les règles de stock et d'emprunt (`StockageBibliothequeMemoireTest`).

## 🏗️ Architecture

Architecture hexagonale (ports & adapters), en monolithe modulaire côté code mais découpée en trois serveurs à l'exécution :

```
src/main/java/com/biblioteque_jeu/
├── domaine/                      Jeu, JeuStocke, Emprunt (aucune dépendance web)
├── ports/                        InterfaceStockageJeu, InterfaceStockageBibliotheque
├── adapters/
│   ├── memoire/                  stockage en mémoire (adapters de sortie)
│   └── web/                      ClientStockageBibliotheque (client HTTP du stockage), ServeurStockage
├── ServerStockageJeu             API HTTP du catalogue détaillé
├── ServerStockageBibliotheque    API HTTP du stock et des emprunts
└── ServerHttpBibliotheque        pages web (adapter d'entrée)
```

Le stock peut être branché soit directement sur `StockageBibliothequeMemoire`, soit sur `ClientStockageBibliotheque` : les deux implémentent le même port `InterfaceStockageBibliotheque`.

## 📁 Contenu du dépôt

```
├── README.md
└── bibliotheque_jeu/
    ├── pom.xml
    └── src/
        ├── main/java/...   code source
        └── test/java/...   tests JUnit 5
```
