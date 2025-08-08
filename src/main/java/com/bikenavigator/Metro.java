package com.bikenavigator;

public class Metro {

    public static int getUnita_from_aria(int pm){
        if (pm < 0) {
            return 0;
        } else if (pm > 100) {
            return 100;
        } else return pm; 
    }

    public static int getUnita_from_qualita(int qualita){
    
        switch(qualita) {
            case 2 -> { return 75; } //bad
            case 1 -> { return 50; } //medium
            case 0 -> { return 25; } //good       
        }
        return 0; 
    }

    public static int getUnita_from_highway(String highway){ 
        switch (highway) {
            case "path": return 90;
            case "primary": return 80;
            case "footway": return 70;
            case "living_street": return 60;
            case "service": return 50; 
            case "residential": return 40;
            case "pedestrian": return 30;
            case "tertiary": return 20;
            case "cycleway": return 10;
            
            /* AI
            case "primary": return 90;
            case "path": return 80;
            case "footway": return 70;
            case "service": return 60;
            case "tertiary": return 50; 
            case "pedestrian": return 40;
            case "residential": return 30;
            case "living_street": return 20;
            case "cycleway": return 10;
            */
        }        
        return 100;
    }

}
