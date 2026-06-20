# Projet : caffeineChat (version niveau BUT Info - 1re annee)

Application de chat qui tourne **dans le terminal**, en **Java**, avec le **reseau de base** (`Socket` / `ServerSocket`), en mode **client-serveur**.

> Ce document est un plan simple a donner a Claude Code pour generer le projet. Le code doit rester simple (niveau premiere annee), sans classes ou outils avances.

---

## 0. Conventions de code a respecter partout

- **Indentation : tabulations** (pas d'espaces).
- **Accolades style Allman** : l'accolade ouvrante `{` est toujours seule sur sa propre ligne, jamais a la fin d'une ligne.

Exemple correct (Allman + tabulation) :

```java
public class Exemple
{
	public static void main(String[] args)
	{
		if (args.length > 0)
		{
			System.out.println("Bonjour");
		}
		else
		{
			System.out.println("Pas d'argument");
		}
	}
}
```

- Pas de lambda, pas de stream, pas de generics avances.
- Pas de Maven : on compile a la main avec `javac` / `java`.
- On reste sur des classes simples avec des `Thread` classiques (`extends Thread`), pas de `ExecutorService`.
- Pas de `ConcurrentHashMap` : une simple `ArrayList`, protegée avec le mot-cle `synchronized` quand plusieurs threads y touchent.

---

## 1. Objectif

- Un **serveur** qui accepte plusieurs clients en meme temps.
- Un **client** qui se connecte et qui peut envoyer/recevoir des messages.
- Quelques commandes simples : pseudo, message prive, liste des connectes.

---

## 2. Architecture (vue simple)

```
              +------------------------+
              |        Serveur         |
              |     (ServerSocket)     |
              +-----------+------------+
                          |
        +------------------+------------------+
        |                  |                  |
  +-----+-----+      +-----+-----+      +-----+-----+
  |GestionClient|    |GestionClient|    |GestionClient|
  |  (Thread)   |    |  (Thread)   |    |  (Thread)   |
  +-----+-----+      +-----+-----+      +-----+-----+
        |                  |                  |
  +-----+-----+      +-----+-----+      +-----+-----+
  |   Client    |    |   Client    |    |   Client    |
  | (terminal 1)|    | (terminal 2)|    | (terminal 3)|
  +-------------+    +-------------+    +-------------+
```

- Le serveur ecoute sur un port (exemple : `5000`).
- A chaque fois qu'un client se connecte, le serveur cree un objet `GestionClient` qui tourne dans **son propre thread**.
- Le serveur garde une liste (`ArrayList<GestionClient>`) de tous les clients connectes, pour pouvoir envoyer un message a tout le monde (diffusion).
- Le client a besoin de **deux threads** :
  - un qui lit le clavier (`Scanner` sur `System.in`) et envoie au serveur,
  - un qui ecoute en permanence ce que le serveur renvoie, et l'affiche.

---

## 3. Structure des fichiers (pas de Maven, tout simple)

```
caffeineChat/
|-- README.md
`-- src/
    |-- Serveur.java
    |-- GestionClient.java
    |-- Client.java
    `-- EcouteServeur.java
```

Pas de package complique : tous les fichiers peuvent rester dans le meme dossier, sans `package` (ou un seul `package caffeinechat;` partout si on veut etre propre).

---

## 4. Detail de chaque fichier

### 4.1 `Serveur.java`

Role : ouvrir le port, accepter les connexions, garder la liste des clients.

```java
import java.io.*;
import java.net.*;
import java.util.ArrayList;

public class Serveur
{
	public static ArrayList<GestionClient> listeClients = new ArrayList<GestionClient>();

	public static void main(String[] args) throws IOException
	{
		ServerSocket serverSocket = new ServerSocket(5000);
		System.out.println("Serveur caffeineChat demarre sur le port 5000...");

		while (true)
		{
			Socket socketClient = serverSocket.accept();
			GestionClient gestion = new GestionClient(socketClient);

			synchronized (listeClients)
			{
				listeClients.add(gestion);
			}

			gestion.start();
		}
	}

	// Envoie un message a tous les clients connectes
	public static void diffuser(String message, GestionClient expediteur)
	{
		synchronized (listeClients)
		{
			for (GestionClient g : listeClients)
			{
				if (g != expediteur)
				{
					g.envoyer(message);
				}
			}
		}
	}

	// Retire un client de la liste (quand il se deconnecte)
	public static void retirerClient(GestionClient g)
	{
		synchronized (listeClients)
		{
			listeClients.remove(g);
		}
	}
}
```

### 4.2 `GestionClient.java`

Role : gerer **un seul** client, dans un thread a lui. Lit ce que le client envoie, et reagit selon le contenu.

```java
import java.io.*;
import java.net.*;

public class GestionClient extends Thread
{
	private Socket socket;
	private BufferedReader lecteur;
	private PrintWriter ecrivain;
	private String pseudo;

	public GestionClient(Socket socket) throws IOException
	{
		this.socket = socket;
		this.lecteur = new BufferedReader(new InputStreamReader(socket.getInputStream()));
		this.ecrivain = new PrintWriter(socket.getOutputStream(), true);
	}

	public void run()
	{
		try
		{
			ecrivain.println("Quel est ton pseudo ?");
			pseudo = lecteur.readLine();

			Serveur.diffuser(pseudo + " a rejoint le chat.", this);

			String ligne;
			while ((ligne = lecteur.readLine()) != null)
			{
				if (ligne.equals("/quit"))
				{
					break;
				}
				else if (ligne.startsWith("/msg "))
				{
					// /msg pseudo message
					traiterMessagePrive(ligne);
				}
				else if (ligne.equals("/who"))
				{
					envoyer("Utilisateurs connectes : " + Serveur.listeClients.size());
				}
				else
				{
					Serveur.diffuser(pseudo + " : " + ligne, this);
				}
			}
		}
		catch (IOException e)
		{
			System.out.println("Erreur avec le client " + pseudo);
		}
		finally
		{
			Serveur.retirerClient(this);
			Serveur.diffuser(pseudo + " a quitte le chat.", this);
			try
			{
				socket.close();
			}
			catch (IOException e)
			{
				// rien a faire
			}
		}
	}

	private void traiterMessagePrive(String ligne)
	{
		// on enleve "/msg " puis on separe le pseudo cible du message
		String reste = ligne.substring(5);
		int espace = reste.indexOf(" ");

		if (espace == -1)
		{
			envoyer("Usage : /msg pseudo message");
			return;
		}

		String pseudoCible = reste.substring(0, espace);
		String contenu = reste.substring(espace + 1);

		synchronized (Serveur.listeClients)
		{
			for (GestionClient g : Serveur.listeClients)
			{
				if (g.pseudo.equals(pseudoCible))
				{
					g.envoyer("(prive) " + pseudo + " : " + contenu);
					return;
				}
			}
		}

		envoyer("Utilisateur introuvable : " + pseudoCible);
	}

	public void envoyer(String message)
	{
		ecrivain.println(message);
	}
}
```

### 4.3 `Client.java`

Role : se connecter au serveur, demander le pseudo, lancer le thread d'ecoute, puis lire le clavier en boucle.

```java
import java.io.*;
import java.net.*;
import java.util.Scanner;

public class Client
{
	public static void main(String[] args) throws IOException
	{
		Socket socket = new Socket("localhost", 5000);
		BufferedReader lecteur = new BufferedReader(new InputStreamReader(socket.getInputStream()));
		PrintWriter ecrivain = new PrintWriter(socket.getOutputStream(), true);
		Scanner clavier = new Scanner(System.in);

		// Premiere ligne envoyee par le serveur : la demande de pseudo
		System.out.println(lecteur.readLine());
		String pseudo = clavier.nextLine();
		ecrivain.println(pseudo);

		// Thread separe pour ecouter le serveur en continu
		EcouteServeur ecoute = new EcouteServeur(lecteur);
		ecoute.start();

		System.out.println("Tu peux taper tes messages. Tape /quit pour quitter.");

		String ligne;
		while (true)
		{
			ligne = clavier.nextLine();
			ecrivain.println(ligne);

			if (ligne.equals("/quit"))
			{
				break;
			}
		}

		socket.close();
	}
}
```

### 4.4 `EcouteServeur.java`

Role : tourne dans un thread a part, lit en boucle ce que le serveur envoie, et l'affiche dans le terminal.

```java
import java.io.*;

public class EcouteServeur extends Thread
{
	private BufferedReader lecteur;

	public EcouteServeur(BufferedReader lecteur)
	{
		this.lecteur = lecteur;
	}

	public void run()
	{
		try
		{
			String ligne;
			while ((ligne = lecteur.readLine()) != null)
			{
				System.out.println(ligne);
			}
		}
		catch (IOException e)
		{
			System.out.println("Connexion au serveur perdue.");
		}
	}
}
```

---

## 5. Commandes disponibles (cote client)

| Commande                 | Effet                                              |
|---------------------------|-----------------------------------------------------|
| `<texte libre>`           | Envoie un message a tout le monde                    |
| `/msg <pseudo> <message>` | Envoie un message prive a `<pseudo>`                 |
| `/who`                    | Affiche le nombre d'utilisateurs connectes           |
| `/quit`                   | Quitte le chat proprement                            |

---

## 6. Etapes d'implementation (ordre conseille)

1. Ecrire `Serveur.java` tout seul, juste pour accepter une connexion et faire un echo simple (renvoyer ce qu'on recoit).
2. Ecrire `Client.java` tout seul, en mode bloquant (sans thread d'ecoute), juste pour valider que la connexion marche.
3. Ajouter `GestionClient.java` pour gerer plusieurs clients en meme temps (un thread par client).
4. Ajouter la diffusion (`Serveur.diffuser`) pour que tout le monde recoive les messages des autres.
5. Ajouter `EcouteServeur.java` cote client, pour pouvoir ecrire et recevoir en meme temps.
6. Ajouter les commandes `/msg`, `/who`, `/quit`.
7. Gerer les cas simples d'erreur : client qui se deconnecte brutalement (`readLine()` renvoie `null`).
8. Ecrire un `README.md` avec les commandes de compilation et de lancement.

---

## 7. Points d'attention (niveau debutant)

- Toujours fermer le `Socket` a la fin (bloc `finally` ou `try` avec fermeture explicite).
- Le `synchronized` sert a eviter que deux threads modifient la `ArrayList` des clients en meme temps : sans ca, le programme peut planter de facon aleatoire.
- Si `lecteur.readLine()` renvoie `null`, ca veut dire que le client (ou le serveur) a ferme la connexion.
- Ne pas oublier `socket.getOutputStream()` avec `autoFlush = true` dans le `PrintWriter` (le `true` dans `new PrintWriter(out, true)`), sinon les messages ne partent pas tout de suite.

---

## 8. Compilation et lancement

```bash
# Se placer dans le dossier src
cd caffeineChat/src

# Compiler tous les fichiers
javac *.java

# Lancer le serveur (terminal 1)
java Serveur

# Lancer un client (terminal 2, 3, 4...)
java Client
```

---

## 9. Pour aller plus loin (apres la version de base)

- Changer de pseudo en cours de route (`/nick`).
- Empecher deux personnes d'avoir le meme pseudo.
- Ajouter des couleurs dans le terminal (codes ANSI).
- Sauvegarder l'historique des messages dans un fichier texte cote serveur.