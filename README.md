# ☕ caffeineChat

> Un chat en terminal, en Java pur, qui tourne en **client-serveur** sur le réseau local.

![Java](https://img.shields.io/badge/Java-pur%20JDK-orange)
![Build](https://img.shields.io/badge/build-javac-blue)
![Niveau](https://img.shields.io/badge/niveau-BUT%20Info%201re%20ann%C3%A9e-green)

caffeineChat est une petite application de messagerie en ligne de commande.
Un serveur héberge un salon de discussion ; plusieurs clients s'y connectent
depuis le même réseau local et discutent en temps réel. Les serveurs
s'annoncent tout seuls sur le réseau : côté client, **rien à configurer**, on
choisit le chat dans une liste.

---

## ✨ Fonctionnalités

- 💬 **Messagerie de groupe** en temps réel (diffusion à tous les connectés).
- 📡 **Découverte automatique** des chats sur le réseau local (broadcast UDP) —
  pas d'adresse IP à taper.
- 🏷️ **Nom de salon** personnalisé, ou nom automatique (`caffeineChat`,
  `caffeineChat2`, `caffeineChat3`...).
- 🔒 **Mot de passe** optionnel, défini au lancement du serveur.
- ✉️ **Messages privés**, liste des connectés, déconnexion propre.
- 🧵 Multi-clients via des **threads** classiques, sans dépendance externe.

---

## 🏗️ Architecture

```
                    +------------------------+
                    |        Serveur         |
                    |     (ServerSocket)     |
                    +-----------+------------+
                                |
          +---------------------+---------------------+
          |                     |                     |
   +------+------+       +------+------+       +------+------+
   |GestionClient|       |GestionClient|       |GestionClient|
   |  (Thread)   |       |  (Thread)   |       |  (Thread)   |
   +------+------+       +------+------+       +------+------+
          |                     |                     |
     +----+----+           +----+----+           +----+----+
     | Client  |           | Client  |           | Client  |
     +---------+           +---------+           +---------+
```

- Le serveur accepte les connexions et gère un `GestionClient` (un **thread**)
  par client.
- En parallèle, un thread `Decouverte` **annonce** le chat en UDP broadcast.
- Chaque client a deux flux : il lit le clavier et envoie, et un thread
  `EcouteServeur` affiche en continu ce que le serveur renvoie.

---

## 📦 Prérequis

- **JDK** (Java) installé — vérifie avec `java -version` et `javac -version`.
- Tous les participants doivent être sur le **même réseau local** (même WiFi / box).

---

## 🚀 Installation & compilation

```bash
cd src
javac *.java
```

Aucune dépendance, aucun Maven : compilation directe avec `javac`.

---

## ▶️ Utilisation

### 1. Lancer un serveur

```bash
java Serveur
```

Le serveur pose deux questions :

| Question        | Si tu laisses vide                                            |
|-----------------|--------------------------------------------------------------|
| Nom du chat     | Nom auto : `caffeineChat`, puis `caffeineChat2`, `caffeineChat3`... |
| Mot de passe    | Aucun mot de passe demandé aux clients                       |

### 2. Rejoindre depuis un client

```bash
java Client
```

Le client cherche les chats disponibles, les affiche, et tu choisis par numéro :

```
Recherche des chats disponibles sur le reseau...
Chats disponibles :
1) caffeineChat
2) Salon-DevWeb
Numero du chat a rejoindre : 1
```

S'il y a un mot de passe, il est demandé avant le pseudo.

---

## ⌨️ Commandes (côté client)

| Commande                  | Effet                                      |
|---------------------------|--------------------------------------------|
| `<texte libre>`           | Envoie un message à tout le monde          |
| `/msg <pseudo> <message>` | Envoie un message privé à `<pseudo>`       |
| `/who`                    | Affiche le nombre d'utilisateurs connectés |
| `/quit`                   | Quitte le chat proprement                  |

---

## 🗂️ Structure du projet

```
caffeineChat/
├── README.md
└── src/
    ├── Serveur.java         # accepte les connexions, garde la liste, diffuse
    ├── GestionClient.java   # gère un client (un thread), mot de passe, commandes
    ├── Client.java          # découvre les chats, se connecte, envoie au clavier
    ├── EcouteServeur.java   # thread client : affiche ce que le serveur envoie
    └── Decouverte.java      # annonce (serveur) + écoute (client) en UDP broadcast
```

---

## ⚠️ Limites connues

- La découverte par **broadcast UDP** ne traverse pas les routeurs : ça marche
  sur un même réseau local, pas entre réseaux différents (ni sur Internet).
- Le menu du client attend un **numéro** : taper autre chose provoque une erreur.
- Le mot de passe circule **en clair** (pas de chiffrement) — suffisant pour un
  usage local / pédagogique.

---

## 🔧 Pour aller plus loin

- Changer de pseudo en cours de route (`/nick`).
- Empêcher deux pseudos identiques.
- Couleurs dans le terminal (codes ANSI).
- Historique des messages sauvegardé côté serveur.
