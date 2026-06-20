import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.Scanner;

public class Serveur
{
	public static ArrayList<GestionClient> listeClients = new ArrayList<GestionClient>();

	// Mot de passe demande aux clients ("" = aucun mot de passe)
	public static String motDePasse = "";

	public static void main(String[] args) throws IOException
	{
		Scanner clavier = new Scanner(System.in);

		System.out.print("Nom du chat (laisse vide pour un nom automatique) : ");
		String nom = clavier.nextLine();
		if (nom.equals(""))
		{
			nom = nomAutomatique();
		}

		System.out.print("Mot de passe pour le chat (laisse vide pour aucun) : ");
		motDePasse = clavier.nextLine();

		// Port 0 = le systeme choisit un port libre (plusieurs chats peuvent coexister)
		ServerSocket serverSocket = new ServerSocket(0);
		int port = serverSocket.getLocalPort();

		// Annonce le chat sur le reseau local pour que les clients le voient
		Decouverte annonce = new Decouverte(nom, port);
		annonce.start();

		System.out.println("Chat \"" + nom + "\" demarre sur le port " + port + "...");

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

	// Choisit "caffeineChat", puis "caffeineChat2", "caffeineChat3"... selon les chats deja presents
	public static String nomAutomatique()
	{
		ArrayList<String> serveurs = Decouverte.ecouter(1500);

		String nom = "caffeineChat";
		int n = 2;
		while (nomExiste(nom, serveurs))
		{
			nom = "caffeineChat" + n;
			n++;
		}
		return nom;
	}

	private static boolean nomExiste(String nom, ArrayList<String> serveurs)
	{
		for (String entree : serveurs)
		{
			int barre = entree.indexOf("|");
			String nomExistant = entree.substring(0, barre);
			if (nomExistant.equals(nom))
			{
				return true;
			}
		}
		return false;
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
