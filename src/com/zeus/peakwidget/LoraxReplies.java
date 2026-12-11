package com.zeus.peakwidget;
import java.util.concurrent.CompletableFuture;

/** A correlated device reply confirms a request; an Android write callback does not. */
final class LoraxReplies {
    static final class Pending {
        final int sequence;
        final CompletableFuture<byte[]> future=new CompletableFuture<>();
        Pending(int sequence){this.sequence=sequence;}
    }
    private Pending pending;
    synchronized Pending begin(int sequence){
        if(sequence<1||sequence>65535)throw new IllegalArgumentException("Sequence");
        Pending old=pending;
        if(old!=null&&!old.future.isDone())throw new IllegalStateException("A request is already pending");
        Pending next=new Pending(sequence);pending=next;return next;
    }
    synchronized void receive(byte[] packet){
        Pending current=pending;
        if(current==null||packet==null||packet.length<3)return;
        int sequence=(packet[0]&255)|((packet[1]&255)<<8);
        if(sequence!=current.sequence)return;
        try{current.future.complete(Protocol.reply(packet,current.sequence));}
        catch(Exception failure){current.future.completeExceptionally(failure);}
    }
    synchronized void clear(Pending request){if(pending==request)pending=null;}
    synchronized void fail(Exception failure){Pending current=pending;if(current!=null)current.future.completeExceptionally(failure);}
}
