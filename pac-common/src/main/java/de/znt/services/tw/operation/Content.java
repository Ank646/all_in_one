package de.znt.services.tw.operation;

public class Content {
    private String lotNumber;
    private String lotSeq;
    private String program;
    private String testArea;
    private String waferCount;
    private String gecBins;
    private String nbr;
    private String testedDies;
    private String ppoLoss;
    private String probeYield;
    private String netYield;
    private String numSites;
    private Sites[] sites;
    private String output;
    private String exitCode;
    private String error;

    public String getLotNumber() {
        return lotNumber;
    }

    public void setLotNumber(String lotNumber) {
        this.lotNumber = lotNumber;
    }

    public String getLotSeq() {
        return lotSeq;
    }

    public void setLotSeq(String lotSeq) {
        this.lotSeq = lotSeq;
    }

    public String getProgram() {
        return program;
    }

    public void setProgram(String program) {
        this.program = program;
    }

    public String getTestArea() {
        return testArea;
    }

    public void setTestArea(String testArea) {
        this.testArea = testArea;
    }

    public String getWaferCount() {
        return waferCount;
    }

    public void setWaferCount(String waferCount) {
        this.waferCount = waferCount;
    }

    public String getGecBins() {
        return gecBins;
    }

    public void setGecBins(String gecBins) {
        this.gecBins = gecBins;
    }

    public String getNbr() {
        return nbr;
    }

    public void setNbr(String nbr) {
        this.nbr = nbr;
    }

    public String getTestedDies() {
        return testedDies;
    }

    public void setTestedDies(String testedDies) {
        this.testedDies = testedDies;
    }

    public String getPpoLoss() {
        return ppoLoss;
    }

    public void setPpoLoss(String ppoLoss) {
        this.ppoLoss = ppoLoss;
    }

    public String getProbeYield() {
        return probeYield;
    }

    public void setProbeYield(String probeYield) {
        this.probeYield = probeYield;
    }

    public String getNetYield() {
        return netYield;
    }

    public void setNetYield(String netYield) {
        this.netYield = netYield;
    }

    public String getNumSites() {
        return numSites;
    }

    public void setNumSites(String numSites) {
        this.numSites = numSites;
    }

    public Sites[] getSites() {
        return sites;
    }

    public void setSites(Sites[] sites) {
        this.sites = sites;
    }

    public String getOutput() {
        return output;
    }

    public void setOutput(String output) {
        this.output = output;
    }

    public String getExitCode() {
        return exitCode;
    }

    public void setExitCode(String exitCode) {
        this.exitCode = exitCode;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    private class Sites {
        private String site;
        private String probeYields;
        private String netYields;
        private BinDetails[] binDetails;

        public String getSite() {
            return site;
        }

        public void setSite(String site) {
            this.site = site;
        }

        public String getProbeYields() {
            return probeYields;
        }

        public void setProbeYields(String probeYields) {
            this.probeYields = probeYields;
        }

        public String getNetYields() {
            return netYields;
        }

        public void setNetYields(String netYields) {
            this.netYields = netYields;
        }

        public BinDetails[] getBinDetails() {
            return binDetails;
        }

        public void setBinDetails(BinDetails[] binDetails) {
            this.binDetails = binDetails;
        }

        private class BinDetails {
            private String bin;
            private String yield;

            public String getBin() {
                return bin;
            }

            public void setBin(String bin) {
                this.bin = bin;
            }

            public String getYield() {
                return yield;
            }

            public void setYield(String yield) {
                this.yield = yield;
            }
        }
    }
}
