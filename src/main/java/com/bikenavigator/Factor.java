package com.bikenavigator;

public class Factor {
    
    public Double lunghezza_strada;
    public Double qualita_aria;
    public Double qualita_strada;
    public Double highway;

    public Factor(Double lunghezza_strada, Double qualita_aria, Double qualita_strada, Double highway){

        this.lunghezza_strada = lunghezza_strada;
        this.qualita_aria = qualita_aria;
        this.qualita_strada = qualita_strada;
        this.highway = highway;
    }
    
    public Factor(){}

    public void show(){
        System.out.println("lunghezza: "+this.lunghezza_strada+", rumore: "+this.qualita_aria+", qualita: "+this.qualita_strada+", highway: "+this.highway);
    }
}
