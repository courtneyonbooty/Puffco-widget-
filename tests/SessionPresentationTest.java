package com.zeus.peakwidget;
public final class SessionPresentationTest {
    public static void main(String[] args){
        int checks=0;
        for(long age:new long[]{0,700,7999,8000,8100,14000,14999,15000,30000}){
            boolean available=SessionPresentation.reading(true,age<8000,245.5f,age);
            if(available!=(age<15000))throw new AssertionError("Bounded last observation: "+age);
            if(age>=8000&&SessionGate.canStart(true,false,age,5,0,0,true))throw new AssertionError("Display grace cannot authorise heating");checks+=2;
        }
        if(SessionPresentation.reading(false,true,245.5f,100))throw new AssertionError("Disconnect clears immediately");
        if(SessionPresentation.reading(true,true,Float.NaN,100))throw new AssertionError("Missing readings remain unknown");
        if(SessionPresentation.reading(true,true,245.5f,-1))throw new AssertionError("Invalid clock rejected");
        if(!SessionPresentation.reading(true,true,30f,120000))throw new AssertionError("Existing idle read policy retained");
        if(SessionPresentation.remaining(true,8,false,0,0,60,15)!=45)throw new AssertionError("Reported session countdown");
        if(SessionPresentation.remaining(true,8,true,90,20,60,15)!=70)throw new AssertionError("Custom curve countdown");
        if(Float.isFinite(SessionPresentation.remaining(false,8,false,0,0,60,15)))throw new AssertionError("Stale countdown is not predicted");
        if(Float.isFinite(SessionPresentation.remaining(true,7,false,0,0,60,0)))throw new AssertionError("No preheating countdown");
        checks+=4;
        System.out.println("PASS: "+(checks+4)+" bounded session presentation and unchanged command freshness checks");
    }
}
