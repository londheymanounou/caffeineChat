import java.io.*;
import java.net.*;
import java.util.ArrayList;

// Annonce et decouverte des chats sur le reseau local, en UDP broadcast.
public class Decouverte extends Thread
{
	public static final int PORT_DECOUVERTE = 5001;

	private String nom;
	private int portChat;

	public Decouverte(String nom, int portChat)
	{
		this.nom = nom;
		this.portChat = portChat;
	}

	// Cote serveur : annonce le chat sur le reseau toutes les secondes.
	public void run()
	{
		try
		{
			DatagramSocket socket = new DatagramSocket();
			socket.setBroadcast(true);
			InetAddress broadcast = InetAddress.getByName("255.255.255.255");

			String texte = nom + "|" + portChat;
			byte[] donnees = texte.getBytes();

			while (true)
			{
				DatagramPacket paquet = new DatagramPacket(donnees, donnees.length, broadcast, PORT_DECOUVERTE);
				socket.send(paquet);
				Thread.sleep(1000);
			}
		}
		catch (Exception e)
		{
			System.out.println("Annonce reseau arretee.");
		}
	}

	// Cote client (et serveur pour le nom auto) : ecoute les annonces pendant
	// dureeMs et renvoie une liste de chaines "nom|ip|port".
	public static ArrayList<String> ecouter(int dureeMs)
	{
		ArrayList<String> trouves = new ArrayList<String>();
		try
		{
			DatagramSocket socket = new DatagramSocket(null);
			socket.setReuseAddress(true);
			socket.bind(new InetSocketAddress(PORT_DECOUVERTE));
			socket.setSoTimeout(dureeMs);

			long fin = System.currentTimeMillis() + dureeMs;
			byte[] tampon = new byte[256];

			while (System.currentTimeMillis() < fin)
			{
				try
				{
					DatagramPacket paquet = new DatagramPacket(tampon, tampon.length);
					socket.receive(paquet);

					String message = new String(paquet.getData(), 0, paquet.getLength());
					String ip = paquet.getAddress().getHostAddress();

					int barre = message.indexOf("|");
					if (barre != -1)
					{
						String nomRecu = message.substring(0, barre);
						String portRecu = message.substring(barre + 1);
						String entree = nomRecu + "|" + ip + "|" + portRecu;

						if (!trouves.contains(entree))
						{
							trouves.add(entree);
						}
					}
				}
				catch (SocketTimeoutException e)
				{
					// plus rien recu pendant le delai : on arrete d'ecouter
					break;
				}
			}

			socket.close();
		}
		catch (Exception e)
		{
			System.out.println("Impossible d'ecouter le reseau : " + e.getMessage());
		}
		return trouves;
	}
}
