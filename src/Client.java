import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.Scanner;

public class Client
{
	public static void main(String[] args) throws IOException
	{
		Scanner clavier = new Scanner(System.in);

		// Cherche les chats qui s'annoncent sur le reseau local
		System.out.println("Recherche des chats disponibles sur le reseau...");
		ArrayList<String> serveurs = Decouverte.ecouter(2000);

		if (serveurs.size() == 0)
		{
			System.out.println("Aucun chat trouve. Verifie qu'un serveur est lance sur le reseau.");
			return;
		}

		// Affiche la liste numerotee des chats trouves
		System.out.println("Chats disponibles :");
		for (int i = 0; i < serveurs.size(); i++)
		{
			String entree = serveurs.get(i);
			int barre = entree.indexOf("|");
			String nom = entree.substring(0, barre);
			System.out.println((i + 1) + ") " + nom);
		}

		System.out.print("Numero du chat a rejoindre : ");
		int choix = Integer.parseInt(clavier.nextLine());
		if (choix < 1 || choix > serveurs.size())
		{
			System.out.println("Choix invalide.");
			return;
		}

		// L'entree choisie est de la forme "nom|ip|port"
		String entree = serveurs.get(choix - 1);
		int barre1 = entree.indexOf("|");
		int barre2 = entree.indexOf("|", barre1 + 1);
		String hote = entree.substring(barre1 + 1, barre2);
		int port = Integer.parseInt(entree.substring(barre2 + 1));

		Socket socket = new Socket(hote, port);
		BufferedReader lecteur = new BufferedReader(new InputStreamReader(socket.getInputStream()));
		PrintWriter ecrivain = new PrintWriter(socket.getOutputStream(), true);

		// Thread separe : il affiche tout ce que le serveur envoie (demande de mot de
		// passe, demande de pseudo, messages...). On repond juste en tapant au clavier.
		EcouteServeur ecoute = new EcouteServeur(lecteur);
		ecoute.start();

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
