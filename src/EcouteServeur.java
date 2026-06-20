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
