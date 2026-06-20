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
			// Le serveur ne demande le mot de passe que s'il en a defini un
			if (!Serveur.motDePasse.equals(""))
			{
				ecrivain.println("Mot de passe ?");
				String motDePasse = lecteur.readLine();
				if (motDePasse == null || !motDePasse.equals(Serveur.motDePasse))
				{
					ecrivain.println("Mot de passe incorrect. Au revoir.");
					return;
				}
			}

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
			if (pseudo != null)
			{
				Serveur.diffuser(pseudo + " a quitte le chat.", this);
			}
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
