package dev.ccd.content;

import net.minecraft.util.StringRepresentable;

/** CCD window layout policy, independent of the optional Connected implementation. */
public final class HorizontalTankWindows {
    private HorizontalTankWindows() {}
    public enum Style implements StringRepresentable {
        WIDE, ENDS, THIRDS, HORIZONTAL;
        @Override public String getSerializedName(){return name().toLowerCase(java.util.Locale.ROOT);}
        public boolean available(int width,int length){
            return switch(this){case WIDE -> true;case ENDS -> length>=2;case THIRDS -> length>=3;case HORIZONTAL -> width>=3 && width%2==1;};
        }
    }
    public enum Panel implements StringRepresentable {
        CLOSED, WIDE_SINGLE, WIDE_LOW, WIDE_MIDDLE, WIDE_HIGH,
        NARROW_SINGLE, NARROW_LOW, NARROW_MIDDLE, NARROW_HIGH, STRIP;
        @Override public String getSerializedName(){return name().toLowerCase(java.util.Locale.ROOT);}
    }
    public static Panel panel(Style style,boolean open,int width,int length,int vertical,int along,int across){
        if(!open || across!=0 && across!=width-1)return Panel.CLOSED;
        if(style==Style.HORIZONTAL)return vertical==width/2?Panel.STRIP:Panel.CLOSED;
        boolean narrow=style!=Style.WIDE;
        int inset=style==Style.THIRDS?Math.max(1,length/3-1):0;
        if(narrow && along!=inset && along!=length-1-inset)return Panel.CLOSED;
        if(width==1)return narrow?Panel.NARROW_SINGLE:Panel.WIDE_SINGLE;
        if(vertical==0)return narrow?Panel.NARROW_LOW:Panel.WIDE_LOW;
        if(vertical==width-1)return narrow?Panel.NARROW_HIGH:Panel.WIDE_HIGH;
        return narrow?Panel.NARROW_MIDDLE:Panel.WIDE_MIDDLE;
    }
}
