package com.bikenavigator;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import express.Express;

public class Server {
    
	//node properties
	List<Node> nodesFromJson = new ArrayList<>();
	public void loadGeoJsonAsNodes(String filePath) {
		try {
            /*  Create ObjectMapper instance, 
				Parse the .geojson file into a JsonNode, 
				Get the "features" array from the GeoJSON */
			ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(new File(filePath));
            JsonNode features = rootNode.get("features");

            // Loop through each feature and create Node objects
            for (JsonNode feature : features) {
                // Extract properties and geometry
                JsonNode properties = feature.get("properties");                
				String idNode = properties.get("@id").asText();
				idNode = idNode.replace("way/", "").replace("node/", "").trim();
				String highway = "";
				String surface = "";
				String name = "";
				if(properties.get("highway") != null && !properties.get("highway").isNull()) highway = properties.get("highway").asText();
                if(properties.get("surface") != null && !properties.get("surface").isNull()) surface = properties.get("surface").asText();
				if(properties.get("name") != null && !properties.get("name").isNull()) name = properties.get("name").asText();
				Node node = new Node(idNode,"", highway, getRoadQuality(surface), name);
				nodesFromJson.add(node);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
		System.out.println("nodes from json:"+nodesFromJson.size());
    }

	int count = 0;
	private Node getProperties(String id){

		for (Node node : nodesFromJson) {
			if (node.getId().equals(id)) {
				return node;
			}
		}
		return null;
	}

	List<Node> nodesFromRoadData = new ArrayList<>();
	public void loadRoadQualityData(String filePath){
		
		File nodesfile = new File(filePath);
	    try {
	    	FileReader fr = new FileReader(nodesfile);
	    	BufferedReader br = new BufferedReader(fr);
			String temp = br.readLine();
    		boolean firstline = true;
	    	while(temp != null){
				if(!firstline){
	    			String[] parts = temp.split(",");
	    			if(parts.length > 1){ 
						Node n = new Node(parts[3], parts[1] + "," + parts[2]);
						n.setRoad_quality(Integer.parseInt(parts[4]));
						nodesFromRoadData.add(n); 
					}
	    		} else {
	    			firstline = false;
	    		}
				temp = br.readLine();
			}
	    } catch (FileNotFoundException e) {
	        e.printStackTrace();
	    } catch (IOException e) {
	        e.printStackTrace();
	    }

		System.out.println("nodes from roadData:"+nodesFromRoadData.size());
	}
	
	public int getRoadQuality2(String address){
		for (Node node : nodesFromRoadData) {
			if (node.id.contains(address) && !address.isEmpty()) {
				//System.out.println("nodeId:"+node.id+" add: "+address+"   Q: "+node.getRoad_quality());
				return node.getRoad_quality();
			}
		}
		
		return 99;
	}

	AirStation staz1 = new AirStation(null, 44.499059983334519, 11.327526717440112, 0);
	AirStation staz2 = new AirStation(null, 44.482671138769533, 11.35406170088398, 0);
	AirStation staz3 = new AirStation(null, 44.499134335170289, 11.285089594971216, 0);
	
	// Agente atmosferico PM10
	private void getDataQualityAir() throws IOException{
		try {
            // Stazione 1 Porta San Felice
			String apiUrl = "https://opendata.comune.bologna.it/api/explore/v2.1/catalog/datasets/centraline-qualita-aria/records?order_by=reftime%20DESC&limit=10&refine=stazione%3A%22PORTA%20SAN%20FELICE%2C%20BOLOGNA%20PIAZZA%20DI%20PORTA%20SAN%20FELICE%22&refine=agente_atm%3A%22PM10%22";
            URL url = new URL(apiUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            int responseCode = conn.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) { // success
				ObjectMapper objectMapper = new ObjectMapper(); 
				JsonNode jsonNode = objectMapper.readTree(conn.getInputStream());
				JsonNode results = jsonNode.get("results");
				for (JsonNode result : results) {
					if(staz1.nome==null) staz1.setNome(result.get("stazione").asText());
					int value =  result.get("value").asInt();
					staz1.addValue(value);
				}
				staz1.value = staz1.value/10;
                // Close connections
                conn.disconnect();
            } else {
                System.out.println("GET request failed. Response Code: " + responseCode);
            }
			
			// Stazione 2 Via Chiarini
			String apiUrl2 = "https://opendata.comune.bologna.it/api/explore/v2.1/catalog/datasets/centraline-qualita-aria/records?order_by=reftime%20DESC&limit=10&refine=agente_atm%3A%22PM10%22&refine=stazione%3A%22VIA%20CHIARINI%2C%20BOLOGNA%20VIA%20CHIARINI%22";
            URL url2 = new URL(apiUrl2);
            HttpURLConnection conn2 = (HttpURLConnection) url2.openConnection();
            conn2.setRequestMethod("GET");
            responseCode = conn2.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) { // success
				ObjectMapper objectMapper = new ObjectMapper();  
				JsonNode jsonNode = objectMapper.readTree(conn2.getInputStream());
				JsonNode results = jsonNode.get("results");
				for (JsonNode result : results) {
					if(staz2.nome==null) staz2.setNome(result.get("stazione").asText());
					int value =  result.get("value").asInt();
					staz2.addValue(value);
				}
				staz2.value = staz2.value/10;
                // Close connections
                conn2.disconnect();	
			} else {
                System.out.println("GET request failed. Response Code: " + responseCode);
            }

			// Stazione 3 Giardini Margherita
			String apiUrl3 = "https://opendata.comune.bologna.it/api/explore/v2.1/catalog/datasets/centraline-qualita-aria/records?order_by=reftime%20DESC&limit=10&refine=agente_atm%3A%22PM10%22&refine=stazione%3A%22GIARDINI%20MARGHERITA%2C%20BOLOGNA%20VIALE%20BOTTONELLI%22";
            URL url3 = new URL(apiUrl3);
            HttpURLConnection conn3 = (HttpURLConnection) url3.openConnection();
            conn3.setRequestMethod("GET");
            responseCode = conn3.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) { // success
				ObjectMapper objectMapper = new ObjectMapper();  
				JsonNode jsonNode = objectMapper.readTree(conn3.getInputStream());
				JsonNode results = jsonNode.get("results");
				for (JsonNode result : results) {
					if(staz3.nome==null) staz3.setNome(result.get("stazione").asText());
					int value =  result.get("value").asInt();
					staz3.addValue(value);
				}
				staz3.value = staz3.value/10;
                // Close connections
                conn3.disconnect();	
			} else {
                System.out.println("GET request failed. Response Code: " + responseCode);
            }
			
        } catch (Exception e) {
            e.printStackTrace();
        }
		
    } 

	public AirStation getClosestStation(Double lon, Double lat){
	
		double dx = staz1.lon - lon;
		double dy = staz1.lat - lat;
		double distance1 = Math.sqrt(Math.pow(dx, 2) + Math.pow(dy, 2));
		dx = staz2.lon - lon;
		dy = staz2.lat - lat;
		double distance2 = Math.sqrt(Math.pow(dx, 2) + Math.pow(dy, 2));
		dx = staz3.lon - lon;
		dy = staz3.lat - lat;
		double distance3 = Math.sqrt(Math.pow(dx, 2) + Math.pow(dy, 2));
	
		if(distance1 < distance2 && distance1 < distance3) return staz1;
		if(distance2 < distance1 && distance2 < distance3) return staz2; 
		if(distance3 < distance1 && distance3 < distance2) return staz3;

		return null;
	}
	
	// In base alla property:surface vieni ritornata la qualita della strada(0:good, 1:bad, 2:medium) 
	private int getRoadQuality(String surface){
		int quality = 999;
		switch (surface) {
			// GOOD -> 0
			case "asphalt": quality=0;
			case "cement": quality=0;
			case "concrete": quality=0;
			case "metal": quality=0;
			// MID -> 1
			case "compacted": quality=1;
			case "dirt": quality=1;
			// BAD -> 2
			case "paving_stones": quality=2;
			case "paved": quality=2;
			case "unpaved": quality=2;
			case "sett": quality=2;	
			case "wood": quality=2;
			case "fine_gravel": quality=2;
			case "ground": quality=2;
			case "flagging": quality=2;
			case "unhewn_cobblestone": quality=2;
			case "pebblestone": quality=2;
			case "bricks": quality=2;
			
			case "": quality=1;
		}
		if(quality==999){ System.err.println("SURFACE DIVERSA: "+surface);}

		return quality;
	}

	// Inizializzo il grafo aggiungendo i nodi presenti nei file
	public List<Node> initGraph(List<Node> listOfNodes, Factor f) {
    	
    	File edgesfile = new File("data/"+f.lunghezza_strada+f.qualita_aria+f.qualita_strada+f.highway+".csv");
    	
		//creo i collegamenti tra nodi
	    try {
			FileReader fr = new FileReader(edgesfile);
			BufferedReader br = new BufferedReader(fr);
			String temp = br.readLine();
			boolean firstline = true;
			Node nodoSource = null;
			Node nodoDest = null;

			if(firstline){ 
				temp = br.readLine();
				firstline = false; 
			}

			while(temp != null) {
				
				String[] parts = temp.split(",");
				nodoSource = listOfNodes.stream().filter(s -> {return s.getId().equals(parts[2]);}).findAny().orElse(null); 
				nodoDest = listOfNodes.stream().filter(s -> {return s.getId().equals(parts[3]);}).findAny().orElse(null); 
				if(nodoDest == null){ System.out.println("Nodo destinazione null"); }
				
				listOfNodes.remove(nodoSource);
				
				int length = Integer.parseInt(parts[4]);
				int aria = Integer.parseInt(parts[5]);
				int qual = Integer.parseInt(parts[6]);
				int highw = Integer.parseInt(parts[7]);
				
				if(f.lunghezza_strada.equals(1.0) && first==true) {
					Distanza d = new Distanza(parts[2], parts[3], length);
					lista_archi.add(d);
				}
				
				// Somma dei valori già pesati
				int distance = length+aria+qual+highw;

				nodoSource.addDestination(nodoDest, distance);

				listOfNodes.add(nodoSource);
				temp = br.readLine();
			}

			br.close();
	    	
	    } catch (FileNotFoundException e) {
	        e.printStackTrace();
	    } catch (IOException e) {
	        e.printStackTrace();
	    }
	    	
		return listOfNodes;
    }

	public List<Node> initPersonalizedGraph(Factor f){
		
		File edgesfile = new File("data/edges.csv");
    	File nodesfile = new File("data/nodes.csv");
    	
    	List<Node> listOfNodes = new ArrayList<>(); // lista nodi
    	
	    //creo l'array dei nodi semplice
	    try {
	    	FileReader fr = new FileReader(nodesfile);
	    	BufferedReader br = new BufferedReader(fr);
			String temp = br.readLine();
    		boolean firstline = true;
	    	while(temp != null){
				if(!firstline){
	    			String[] parts = temp.split(",");
	    			if(parts.length > 1){
	    				listOfNodes.add(new Node(parts[0], parts[1] + "," + parts[2]));
	    			}
	    				
	    		} else {
	    			firstline = false;
	    		}
				temp = br.readLine();
			}
	    		
	    } catch (FileNotFoundException e) {
	        e.printStackTrace();
	    } catch (IOException e) {
	        e.printStackTrace();
	    }

		// Creo file degli archi con valori già pesati
	    try {
			FileReader fr = new FileReader(edgesfile);
			BufferedReader br = new BufferedReader(fr);
			String temp = br.readLine();
			boolean firstline = true;
		
			String file = "data/"+f.lunghezza_strada+f.qualita_aria+f.qualita_strada+f.highway+".csv";
			Path path = Paths.get(file);

			if(!Files.exists(path)){
				FileWriter fw = new FileWriter(file, false);
            	BufferedWriter bw = new BufferedWriter(fw);
				bw.write("id,osmid,source,target,length,aria,qualità,highway\n");

				if(firstline){ 
					temp = br.readLine();
					firstline = false; 
				}

				while(temp != null) {

					int highw=-1, road=-1, aria=-1;
					String[] parts = temp.split(",");
					
					String id = parts[0];
					String osm_id = parts[1];
					String source = parts[2];
					String target = parts[3];
					double length = Double.parseDouble(parts[4]);
					int lengthmod = (int) (length*f.lunghezza_strada);
					if(getProperties(osm_id)!=null){
						highw = (int) (Metro.getUnita_from_highway(getProperties(osm_id).getHighway())*f.highway);
						Node n = listOfNodes.stream().filter(s -> {return s.getId().equals(source);}).findAny().orElse(null);
						AirStation station = getClosestStation(n.getLon(), n.getLat());
						aria = (int) (Metro.getUnita_from_aria(station.value)*f.qualita_aria);
						road = getRoadQuality2(getProperties(osm_id).getName());
						
						if(road==99)  road = getProperties(osm_id).getRoad_quality();

						road = (int) (Metro.getUnita_from_qualita(road)*f.qualita_strada);

					} else {count++;}
					String line = id+","+osm_id+","+source+","+target+","+lengthmod+","+aria+","+road+","+highw+"\n";
					bw.write(line);
					
					temp = br.readLine();
				}
					bw.close();
			} else {
				//System.out.println("file già presente...");
			}
			
			br.close();
	    	
	    	} catch (FileNotFoundException e) {
	            e.printStackTrace();
	        } catch (IOException e) {
	            e.printStackTrace();
	        }
		return listOfNodes;	
	}

	// Avvio la ricerca del percorso dando partenza, arrivo, algortimo e fattori
	public List<PointOfRoute> startSearchwFactor(String start, String stop, int algoritmo, List<Node> listOfNodes) {	
		
		Node source = listOfNodes.stream().filter(s -> {return s.getCoords().equals(start);}).findAny().orElse(null); 
		Node destination = listOfNodes.stream().filter(s -> {return s.getCoords().equals(stop);}).findAny().orElse(null); 
		PointOfRoute firstNodeFix = null;
		PointOfRoute prelastNodeFix = null;
		PointOfRoute lastNodeFix = null;
			
		List<PointOfRoute> pathInPoints = new ArrayList<>();
		
		if(source == null){
			firstNodeFix = new PointOfRoute(start.split(",")[0], start.split(",")[1]);
			pathInPoints.add(firstNodeFix);
			source = getClosestPoint(start, listOfNodes);    
		}
		if(destination == null){
			destination = getClosestPoint(stop, listOfNodes);
			lastNodeFix = new PointOfRoute(stop.split(",")[0], stop.split(",")[1]);
		}
		
		switch (algoritmo) {
			case 1: {
				// Dijkstra
				calculateShortestPathFromSource(source, destination);
			}    
			case 2: {
				// A*
				calculateShortestPathFromSourceAstar(source, destination);  
			} 
		}
	
		// Get percorso migliore 
		List<Node> path = destination.getShortestPath();
		
		if(path.isEmpty()) {
			path = getclosestPointwPath(destination.getCoords(), listOfNodes);
			prelastNodeFix = new PointOfRoute(destination.getCoords().split(",")[0], destination.getCoords().split(",")[1]);
		}

		if(path != null) distanza = getPathDistance(path);
		else distanza = 0;
		// Creo la stringa con il percorso formato dalle coordinate
		if(path!=null) for(int i=0; i<path.size(); i++){ pathInPoints.add(new PointOfRoute((path.get(i).getCoords().split(",")[0]), path.get(i).getCoords().split(",")[1])); }
		
		if(prelastNodeFix != null){
			pathInPoints.add(prelastNodeFix);
		}
		
		if(lastNodeFix != null){
			pathInPoints.add(lastNodeFix);
		}
		
		return pathInPoints;
		
	}

	// algoritmo dei cammini minimi Dijkstra
    public void calculateShortestPathFromSource(Node source, Node destination) { 
        
		// Distanza dalla sorgente è 0
		source.setDistance(0);

        Set<Node> settledNodes = new HashSet<>();	// Nodi con percorsi minimi determinati
        Set<Node> unsettledNodes = new HashSet<>(); // Nodi con percorsi minimi da determinare

        unsettledNodes.add(source);

        while (!unsettledNodes.isEmpty()) { // termina quando tutti i nodi hanno un percorso

			/* Cerco il nodo non risolto con la distanza minima
			 * Lo rimuovo dai nodi unsettled */
            Node currentNode = getLowestDistanceNode(unsettledNodes); 
            unsettledNodes.remove(currentNode);

			/* Per ogni nodo adiacente al nodo corrente */
            for (Map.Entry<Node, Double> adjacencyPair : currentNode.getAdjacentNodes().entrySet()) {
                Node adjacentNode = adjacencyPair.getKey();

                if(adjacentNode != null) {

					// Get del peso dell'arco tra il currentNode e adjacentNode
                    double edgeWeight = adjacencyPair.getValue();

					// Controllo per aggiornare solo i nodi che non sono ancora settled
                    if (!settledNodes.contains(adjacentNode)) {
                        calculateMinimumDistance(adjacentNode, edgeWeight, currentNode);
                        unsettledNodes.add(adjacentNode);
                    }
                }
            }
            settledNodes.add(currentNode);

            if(currentNode == destination){ /*distanza=destination.getDistance();*/ break; } 
        }
    }

	/* Dato in input il set di nodi unsettled cerca il nodo con la distanza minima
	 * 	- Viene inizializzato con il valore Max
	 *  - ricerca fra i nodi passati in input
	 *  - restituito nodo con la distanza minore 	*/
    private static Node getLowestDistanceNode(Set<Node> unsettledNodes) {
        Node lowestDistanceNode = null;
        double lowestDistance = Double.MAX_VALUE;
        
		for (Node node : unsettledNodes) {

            double nodeDistance = node.getDistance();
            if (nodeDistance < lowestDistance) {
                lowestDistance = nodeDistance;
                lowestDistanceNode = node;
            }
        }
        return lowestDistanceNode;
    }

	/* Calcolo se la distanza minima per raggiungere evaluationNode può essere ridotta passando da sourceNode 
	 * - verifico se la distanza per raggiungere evaluationNode passando per sourceNode è inferiore alla distanza attuale di evaluationNode
	 * - se si aggiorno la distanza di evaluationNode e nello shortest path di evaluationNode aggiungo sourceNode in fondo al percorso 
	*/
    private static void calculateMinimumDistance(Node evaluationNode, double edgeWeigh, Node sourceNode) {
        
		double sourceDistance = sourceNode.getDistance();
        
		if (sourceDistance + edgeWeigh < evaluationNode.getDistance()) {

            evaluationNode.setDistance(sourceDistance + edgeWeigh);
            LinkedList<Node> shortestPath = new LinkedList<>(sourceNode.getShortestPath());
            shortestPath.add(sourceNode);
            evaluationNode.setShortestPath(shortestPath);
        
		}
    }
    
	/* A* */
	public void calculateShortestPathFromSourceAstar(Node source, Node destination) {
		source.setDistance(0);
		Set<Node> settledNodes = new HashSet<>();
		Set<Node> unsettledNodes = new HashSet<>();
		unsettledNodes.add(source);
	
		while (!unsettledNodes.isEmpty()) {
			// Aggiunta destinazione per calcolo dell'euristica
			Node currentNode = getLowestDistanceNode(unsettledNodes, destination);
			unsettledNodes.remove(currentNode);
		
			for (Map.Entry<Node, Double> adjacencyPair : currentNode.getAdjacentNodes().entrySet()) {
				Node adjacentNode = adjacencyPair.getKey();
				
				if(adjacentNode != null) {
					double edgeWeight = adjacencyPair.getValue();
				
					if (!settledNodes.contains(adjacentNode)) {
						calculateMinimumDistance(adjacentNode, edgeWeight, currentNode);
						unsettledNodes.add(adjacentNode);
					}
				}
			}
			settledNodes.add(currentNode);

			if (currentNode == destination) { break; }
		}
	}
	
	// Funzione euristica: usa la distanza euclidea per stimare la distanza fino alla destinazione
	private static int heuristic(Node node, Node destination) {
		double dx = node.getLon() - destination.getLon();
		double dy = node.getLat() - destination.getLat();
		return (int) Math.sqrt(Math.pow(dx, 2) + Math.pow(dy, 2));
	}
	
	// Modifica per tenere conto dell'euristica nella scelta del nodo con la distanza stimata più bassa
	/* f(n)=g(n)+h(n) dove:
		- n è il nodo corrente
 		- g(n) è il costo dal nodo di partenza a quello corrente;
		- h(n) è il costo stimato dal nodo corrente all'obiettivo. 		*/
	private static Node getLowestDistanceNode(Set<Node> unsettledNodes, Node destination) {
		Node lowestDistanceNode = null;
		double lowestFCost = Double.MAX_VALUE;
	
		for (Node node : unsettledNodes) {

			double fCost = node.getDistance() + heuristic(node, destination); //
			if (fCost < lowestFCost) {
				lowestFCost = fCost;
				lowestDistanceNode = node;
			}
		}
		return lowestDistanceNode;
	}

    public Node getClosestPoint(String coords, List<Node> listOfNodes) {
    	
    	Double lat1 = Double.parseDouble(coords.split(",")[0]);
        Double lon1 = Double.parseDouble(coords.split(",")[1]);

        Double min = Double.MAX_VALUE;
        Node returnNode = null;

        for(int i=0; i<listOfNodes.size();i++)
        {
            if(listOfNodes.get(i).getAdjacentNodes().size() > 0) {
                Double lat2 = Double.parseDouble(listOfNodes.get(i).getCoords().split(",")[0]);
                Double lon2 = Double.parseDouble(listOfNodes.get(i).getCoords().split(",")[1]);
				// Distanza tra due punti data lat e long (Haversine formula)
                Double distance = Math.acos(Math.sin(lat1) * Math.sin(lat2) + Math.cos(lat1) * Math.cos(lat2) * Math.cos(lon2 - lon1)) * 6371;
                if (distance < min) {
                    min = distance;
                    returnNode = listOfNodes.get(i);
                }
            }
        }
        return returnNode;	
    }
    
	/* Metodo se non viene trovato uno shortest path per la destinazione. 
	 * Ritorna lo shortest path del nodo più vicino alla destinazione
	*/
    public List<Node> getclosestPointwPath(String coords, List<Node> calculatedNodes)
    {
        Double lat1 = Double.parseDouble(coords.split(",")[0]);
        Double lon1 = Double.parseDouble(coords.split(",")[1]);

        Double min = Double.MAX_VALUE;
        List<Node> returnPath = null;

        for(int i=0; i<calculatedNodes.size(); i++)
        {
            if(calculatedNodes.get(i).getShortestPath().size() > 0)
            { 
                Double lat2 = Double.parseDouble(calculatedNodes.get(i).getCoords().split(",")[0]);
                Double lon2 = Double.parseDouble(calculatedNodes.get(i).getCoords().split(",")[1]);
                Double distance = Math.acos(Math.sin(lat1)*Math.sin(lat2)+Math.cos(lat1)*Math.cos(lat2)*Math.cos(lon2-lon1))*6371;
                if(distance < min)
                {
                    min = distance;
                    returnPath = calculatedNodes.get(i).getShortestPath();
					//distanza = calculatedNodes.get(i).getDistance();
                }
            }
        }
        //System.out.println("distance : " + min);
        return returnPath;
    }
    

	List<Distanza> lista_archi = new ArrayList<>();
	public double getPathDistance(List<Node> path){
		double l=0;
		
		for(int i=0; i<path.size()-1; i++) {
			String id_s = path.get(i).getId();
			String id_d = path.get(i+1).getId();
			for(int j=0; j < lista_archi.size(); j++) {
				if(lista_archi.get(j).id_sorg.equals(id_s) && lista_archi.get(j).id_dest.equals(id_d)){
					l += lista_archi.get(j).distanza;
					break;
				}
			}
		}
		
		return l;
	}

	double distanza;
	boolean first = true;
	public void test() throws IOException{
		
		FileWriter fw = new FileWriter("prova.csv", false);
		BufferedWriter bw = new BufferedWriter(fw);
		// Intestazione
		bw.write("start#stop#fattori#Dijkstra#Astar#distanza#rapporto_l\n");

		for (int i=0; i<200; i++) {
			
			//fattori
			double l = 1.0, a = 0.0, q = 0.0, h = 0.0;
			Factor factor = new Factor(l,a,q,h);		
			List<Node> nodes = initPersonalizedGraph(factor);
			nodes = initGraph(nodes, factor);
			int n = nodes.size();

			// Coppia di nodi casuale
			int st = new Random().nextInt(n);
			int d = new Random().nextInt(n);
			if(st!=d){
				String start = nodes.get(st).getCoords();
				String stop = nodes.get(d).getCoords();

				// [1,0,0,0]
				long tempo1 = testDijkstra(start, stop, nodes, factor);				
				long tempo2 = testAstar(start, stop, nodes, factor);
				double d1 = distanza;
				if(distanza != 0) {
				String line = start+"#"+stop+"#"+"["+l+","+a+","+q+","+h+"]#"+tempo1+"#"+tempo2+"#"+distanza+"#"+distanza/d1+"\n";
				bw.write(line);
				first=false;

				// [0.75,0.25,0,0]
				l = 0.75; a = 0.25; q = 0.0; h = 0.0;
				factor = new Factor(l,a,q,h);
				tempo1 = testDijkstra(start, stop, nodes, factor);				
				tempo2 = testAstar(start, stop, nodes, factor);
				line = start+"#"+stop+"#"+"["+l+","+a+","+q+","+h+"]#"+tempo1+"#"+tempo2+"#"+distanza+"#"+distanza/d1+"\n";
				bw.write(line);
				
				// [0.50,0.50,0,0]
				l = 0.50; a = 0.50; q = 0.0; h = 0.0;
				factor = new Factor(l,a,q,h);
				tempo1 = testDijkstra(start, stop, nodes, factor);
				tempo2 = testAstar(start, stop, nodes, factor);
				line = start+"#"+stop+"#"+"["+l+","+a+","+q+","+h+"]#"+tempo1+"#"+tempo2+"#"+distanza+"#"+distanza/d1+"\n";
				bw.write(line);

				// [0.25,0.75,0,0]
				l = 0.25; a = 0.75; q = 0.0; h = 0.0;
				factor = new Factor(l,a,q,h);
				tempo1 = testDijkstra(start, stop, nodes, factor);
				tempo2 = testAstar(start, stop, nodes, factor);
				line = start+"#"+stop+"#"+"["+l+","+a+","+q+","+h+"]#"+tempo1+"#"+tempo2+"#"+distanza+"#"+distanza/d1+"\n";
				bw.write(line);

				// [0,1,0,0]
				l = 0.0; a = 1.0; q = 0.0; h = 0.0;
				factor = new Factor(l,a,q,h);
				tempo1 = testDijkstra(start, stop, nodes, factor);
				tempo2 = testAstar(start, stop, nodes, factor);
				line = start+"#"+stop+"#"+"["+l+","+a+","+q+","+h+"]#"+tempo1+"#"+tempo2+"#"+distanza+"#"+distanza/d1+"\n";
				bw.write(line);

				// [0.75,0,0.25,0]
				l = 0.75; a = 0.0; q = 0.25; h = 0.0;
				factor = new Factor(l,a,q,h);
				tempo1 = testDijkstra(start, stop, nodes, factor);
				tempo2 = testAstar(start, stop, nodes, factor);
				line = start+"#"+stop+"#"+"["+l+","+a+","+q+","+h+"]#"+tempo1+"#"+tempo2+"#"+distanza+"#"+distanza/d1+"\n";
				bw.write(line);

				// [0.50,0,0.50,0]
				l = 0.50; a = 0.0; q = 0.50; h = 0.0;
				factor = new Factor(l,a,q,h);
				tempo1 = testDijkstra(start, stop, nodes, factor);
				tempo2 = testAstar(start, stop, nodes, factor);
				line = start+"#"+stop+"#"+"["+l+","+a+","+q+","+h+"]#"+tempo1+"#"+tempo2+"#"+distanza+"#"+distanza/d1+"\n";
				bw.write(line);

				// [0.25,0,0.75,0]
				l = 0.25; a = 0.0; q = 0.75; h = 0.0;
				factor = new Factor(l,a,q,h);
				tempo1 = testDijkstra(start, stop, nodes, factor);
				tempo2 = testAstar(start, stop, nodes, factor);
				line = start+"#"+stop+"#"+"["+l+","+a+","+q+","+h+"]#"+tempo1+"#"+tempo2+"#"+distanza+"#"+distanza/d1+"\n";
				bw.write(line);

				// [0,0,1,0]
				l = 0.0; a = 0.0; q = 1.0; h = 0.0;
				factor = new Factor(l,a,q,h);
				tempo1 = testDijkstra(start, stop, nodes, factor);
				tempo2 = testAstar(start, stop, nodes, factor);
				line = start+"#"+stop+"#"+"["+l+","+a+","+q+","+h+"]#"+tempo1+"#"+tempo2+"#"+distanza+"#"+distanza/d1+"\n";
				bw.write(line);

				// [0.75,0,0,0.25]
				l = 0.75; a = 0.0; q = 0.0; h = 0.25;
				factor = new Factor(l,a,q,h);
				tempo1 = testDijkstra(start, stop, nodes, factor);
				tempo2 = testAstar(start, stop, nodes, factor);
				line = start+"#"+stop+"#"+"["+l+","+a+","+q+","+h+"]#"+tempo1+"#"+tempo2+"#"+distanza+"#"+distanza/d1+"\n";
				bw.write(line);

				// [0.5,0,0,0.50]
				l = 0.50; a = 0.0; q = 0.0; h = 0.50;
				factor = new Factor(l,a,q,h);
				tempo1 = testDijkstra(start, stop, nodes, factor);
				tempo2 = testAstar(start, stop, nodes, factor);
				line = start+"#"+stop+"#"+"["+l+","+a+","+q+","+h+"]#"+tempo1+"#"+tempo2+"#"+distanza+"#"+distanza/d1+"\n";
				bw.write(line);

				// [0.25,0,0,0.75]
				l = 0.25; a = 0.0; q = 0.0; h = 0.75;
				factor = new Factor(l,a,q,h);
				tempo1 = testDijkstra(start, stop, nodes, factor);
				tempo2 = testAstar(start, stop, nodes, factor);
				line = start+"#"+stop+"#"+"["+l+","+a+","+q+","+h+"]#"+tempo1+"#"+tempo2+"#"+distanza+"#"+distanza/d1+"\n";
				bw.write(line);

				// [0,0,0,1]
				l = 0.0; a = 0.0; q = 0.0; h = 1.0;
				factor = new Factor(l,a,q,h);
				tempo1 = testDijkstra(start, stop, nodes, factor);
				tempo2 = testAstar(start, stop, nodes, factor);
				line = start+"#"+stop+"#"+"["+l+","+a+","+q+","+h+"]#"+tempo1+"#"+tempo2+"#"+distanza+"#"+distanza/d1+"\n";
				bw.write(line);
				} else i--;
			} else {
				i--;
			}
		}		
		bw.close();

		System.out.println("Test completato.");
	}

	public long testDijkstra(String start, String stop, List<Node> nodes, Factor f){
		// Dijkstra
		long time_start1 = System.currentTimeMillis();
		nodes.clear();
		nodes = initPersonalizedGraph(f);
		nodes = initGraph(nodes, f);
		List<PointOfRoute> path1 = startSearchwFactor(start, stop, 1, nodes);
		long time_stop1 = System.currentTimeMillis();
		long tempo1 = time_stop1-time_start1;

		return tempo1;
	}

	public long testAstar(String start, String stop, List<Node> nodes, Factor f){
		// A star
		long time_start2 = System.currentTimeMillis();
		nodes.clear();
		nodes = initPersonalizedGraph(f);
		nodes = initGraph(nodes, f);
		List<PointOfRoute> path2 = startSearchwFactor(start, stop, 2, nodes);
		long time_stop2 = System.currentTimeMillis();
		long tempo2 = time_stop2-time_start2;
		return tempo2;
	}

    public static void main(String[] args) throws IOException { 

        Server server = new Server();
        
		// load edges properties
		server.loadGeoJsonAsNodes("data/data.geojson");
		// Get API air quality data 
		server.getDataQualityAir();
		// Get Road quality data
		server.loadRoadQualityData("data/roadData.csv");

		Express app = new Express();
		app.get("/", (req, res) -> {
			res.send("hello world");
			System.out.println("Client connesso");
			
		});

        app.get("/route", (req, res) -> {
			System.out.println("New request"); 
			//http://localhost:4000/route?start=11.3464154,44.5041587&stop=11.3429662,44.4912359&alg=1&l=0.25&r=0.25&q=0.25&h=0.25

			String start = req.query("start");
			String dest = req.query("stop");
			int algoritmo = Integer.parseInt(req.query("alg"));
			//fattori
			double l = Double.parseDouble(req.query("l"));
			double r = Double.parseDouble(req.query("r"));
			double q = Double.parseDouble(req.query("q"));
			double h = Double.parseDouble(req.query("h"));
			
			Double tot = l + r + q + h; 	
			if (tot.equals(1.0)) {
				Factor factor = new Factor(l,r,q,h);		
				factor.show();
				
				System.out.println("start:"+start+", dest:"+dest+" alg: "+algoritmo);

				// creare file personalizzato con i seguenti valori
				// id,source,target,length*l,rumore*r,qualità*q,highway*h
				List<Node> nodes = server.initPersonalizedGraph(factor);
				// inizializzo il grafo con i nodi
				//Graph graphInstance = server.initGraph(nodes, factor);
				nodes = server.initGraph(nodes, factor);
				
				int time_start = (int)System.currentTimeMillis();
				List<PointOfRoute> path = server.startSearchwFactor(start, dest, algoritmo, nodes);
				int time_stop = (int)System.currentTimeMillis();
				int tempo = time_stop-time_start;
				System.out.println("Velocità algoritmo "+algoritmo+": "+tempo);

				String toReturn = "";
				if(path!=null) for(int i=0; i<path.size(); i++){ toReturn += path.get(i).getStringLonLat() + ";"; }
				
				res.send(toReturn);
			} else { 
				System.err.println("La somma dei fattori deve essere 1!");
				res.send("La somma dei fattori deve essere 1!"); 
			} 
		});

		app.get("/test", (req, res) -> {
			server.test();
			res.send("Test Completato!");
		});

        app.listen(4000);
		
    }

	public class AirStation {

		public String nome;
		public Double lat;
		public Double lon;
		public int value;

		public AirStation(String nome, Double lat, Double lon, int value){
			this.nome=nome;
			this.lat=lat;
			this.lon=lon;
			this.value=value;
		}

		public void addValue(int v){
			this.value += v;
		}
	
		public void setNome(String s){ this.nome=s; }
	}

    public class PointOfRoute{
		private String Lat;
		private String Lon;
		
		public PointOfRoute(String lat, String lon)
		{
			this.Lat = lat;
			this.Lon = lon;
		}
		
		public String getLat() {
			return this.Lat;
		}
		
		public String getLon() {
			return this.Lon;
		}
		
		public String getStringLatLon() {
			return this.Lat + "," + this.Lon;
		}
		
		public String getStringLonLat() {
			return this.Lon + "," + this.Lat;
		}
	}
	
	public class Node {

        private String id;
        private String coords;
        private List<Node> shortestPath = new LinkedList<>();
        private double distance = Double.MAX_VALUE;
        Map<Node, Double> adjacentNodes = new HashMap<>();

		private String highway;
		private String name;
		private int road_quality;

		private double lon;
		private double lat; 

        public void addDestination(Node destination, double distance) {
            adjacentNodes.put(destination, distance);
        }

		public double getLon(){ return lon; }
		public double getLat(){ return lat; }
		public void setLon(String coords){ if(coords.split(",").length>1) this.lon = Double.parseDouble(coords.split(",")[0]);}
		public void setLat(String coords){ if(coords.split(",").length>1) this.lat = Double.parseDouble(coords.split(",")[1]);}
		public String getName(){ return name; }


		// coords = lon, lat
        public Node(String id, String coords) {
            this.id = id;
            this.coords = coords;
			setLon(coords);
			setLat(coords);
        }

		public Node(String id, String coords, String highway, int road_quality, String name) {
            this.id = id;
            this.coords = coords;
			setLon(coords);
			setLat(coords);
			this.highway = highway;
			this.road_quality = road_quality;
			this.name = name;
        }

        public String getCoords() {
            return this.coords;
        }

        public Map<Node, Double> getAdjacentNodes() {
            return this.adjacentNodes;
        }

        public void setDistance(double val) {
            this.distance = val;
        }

        public double getDistance() {
            return this.distance;
        }

        public void setShortestPath(List<Node> sp) {
            this.shortestPath = sp;
        }

        public List<Node> getShortestPath() {
            return this.shortestPath;
        }

        public String getId(){
            return this.id;
        }

		public void setHighway(String highway){ this.highway=highway; }
		public String getHighway(){ return this.highway; }
		public void setRoad_quality(int road_quality){ this.road_quality=road_quality; }
		public int getRoad_quality(){ return this.road_quality; }		

	}

    public class Graph {

        private Set<Node> nodes = new HashSet<>();

        public void addNode(Node nodeA) {
            nodes.add(nodeA);
        }

        public Set<Node> getNodes() {
            return this.nodes;
        }

    }

	// per test
	public class Distanza{
		String id_sorg;
		String id_dest;
		double distanza;

		public Distanza(String sorg, String dest, double l){
			id_sorg = sorg;
			id_dest = dest;
			distanza = l;
		}

	}

}