package nz.fitness.tracker;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

final class FitnessChime {
    static final int RATE=22_050;
    private static final double[] PITCH={523.251,659.255,783.991};
    static byte[] wave(){
        int samples=RATE*105/100, bytes=samples*2;
        ByteBuffer b=ByteBuffer.allocate(44+bytes).order(ByteOrder.LITTLE_ENDIAN);
        put(b,"RIFF");b.putInt(36+bytes);put(b,"WAVE");put(b,"fmt ");b.putInt(16);
        b.putShort((short)1).putShort((short)1).putInt(RATE).putInt(RATE*2).putShort((short)2).putShort((short)16);
        put(b,"data");b.putInt(bytes);
        for(int i=0;i<samples;i++){
            double t=i/(double)RATE,sum=0;
            for(int j=0;j<PITCH.length;j++){
                double n=t-j*0.18;
                if(n<0||n>0.66)continue;
                double envelope=Math.min(1,n/0.018)*Math.exp(-6.6*n)*Math.min(1,(0.66-n)/0.09);
                double phase=2*Math.PI*PITCH[j]*n;
                sum+=envelope*(0.82*Math.sin(phase)+0.14*Math.sin(phase*2)+0.04*Math.sin(phase*3));
            }
            b.putShort((short)Math.round(9500*sum));
        }
        return b.array();
    }
    private static void put(ByteBuffer b,String s){b.put(s.getBytes(StandardCharsets.US_ASCII));}
}
