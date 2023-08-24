package health.medunited.nfcapp_android.egk;

public class APDUTiming {
    private String apduPrefix;
    private long start;

    private long end;

    @Override
    public String toString() {
        return  apduPrefix + "," + start +"," + end ;
    }

    public APDUTiming(String apduPrefix) {
        setApduPrefix(apduPrefix);
        start = System.currentTimeMillis();
    }

    public void stop() {
        end = System.currentTimeMillis();
    }

    public long getDifference() {
        return end-start;
    }

    public String getApduPrefix() {
        return apduPrefix;
    }

    public void setApduPrefix(String apduPrefix) {
        this.apduPrefix = apduPrefix;
    }

    public long getStart() {
        return start;
    }

    public void setStart(long start) {
        this.start = start;
    }

    public long getEnd() {
        return end;
    }

    public void setEnd(long end) {
        this.end = end;
    }

}