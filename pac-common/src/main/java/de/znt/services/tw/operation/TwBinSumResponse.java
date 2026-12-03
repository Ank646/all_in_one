/*
 * Copyright (c) 2024, by znt Zentren fuer Neue Technologien GmbH.
 * All Rights Reserved.
 *
 * znt Zentren fuer Neue Technologien GmbH ("ZNT")
 * Lena-Christ-Str. 2
 * 82031 Gruenwald
 * GERMANY
 * +49 (89) 6418080
 *
 * This software is furnished under a license and may only be used,
 * copied, modified or distributed in accordance with the terms of such
 * license or as otherwise permitted by ZNT or an authorized third party.
 *
 * ZNT's warranty for the software and liability in connection with this
 * software are limited in accordance with the applicable license terms.
 */

package de.znt.services.tw.operation;

public class TwBinSumResponse
{
    private boolean success = false;

    private String description;

    private Object content;

    public TwBinSumResponse()
    {
    }

    public String getDescription()
    {
        return description;
    }

    public void setDescription(String description)
    {
        this.description = description;
    }

    public Object getContent()
    {
        return content;
    }

    public void setContent(Object content)
    {
        this.content = content;
    }

    public boolean isSuccess()
    {
        return success;
    }

    public void setSuccess(boolean success)
    {
        this.success = success;
    }

    private class Content
    {
        private String facility;
        private String lot;
        private String lotSeq;
        private String program;
        private String testArea;
        private String waferCount;
        private String gecBins;
        private String numDie;
        private String nbr;
        private String testedDies;
        private String ppoLoss;
        private String netYield;
        private Bins[] bins;

        public String getFacility()
        {
            return facility;
        }

        public void setFacility(String facility)
        {
            this.facility = facility;
        }

        public String getLot()
        {
            return lot;
        }

        public void setLot(String lot)
        {
            this.lot = lot;
        }

        public String getLotSeq()
        {
            return lotSeq;
        }

        public void setLotSeq(String lotSeq)
        {
            this.lotSeq = lotSeq;
        }

        public String getProgram()
        {
            return program;
        }

        public void setProgram(String program)
        {
            this.program = program;
        }

        public String getTestArea()
        {
            return testArea;
        }

        public void setTestArea(String testArea)
        {
            this.testArea = testArea;
        }

        public String getWaferCount()
        {
            return waferCount;
        }

        public void setWaferCount(String waferCount)
        {
            this.waferCount = waferCount;
        }

        public String getGecBins()
        {
            return gecBins;
        }

        public void setGecBins(String gecBins)
        {
            this.gecBins = gecBins;
        }

        public String getNumDie()
        {
            return numDie;
        }

        public void setNumDie(String numDie)
        {
            this.numDie = numDie;
        }

        public String getNbr()
        {
            return nbr;
        }

        public void setNbr(String nbr)
        {
            this.nbr = nbr;
        }

        public String getTestedDies()
        {
            return testedDies;
        }

        public void setTestedDies(String testedDies)
        {
            this.testedDies = testedDies;
        }

        public String getPpoLoss()
        {
            return ppoLoss;
        }

        public void setPpoLoss(String ppoLoss)
        {
            this.ppoLoss = ppoLoss;
        }

        public String getNetYield()
        {
            return netYield;
        }

        public void setNetYield(String netYield)
        {
            this.netYield = netYield;
        }

        public Bins[] getBins()
        {
            return bins;
        }

        public void setBins(Bins[] bins)
        {
            this.bins = bins;
        }

        private class Bins
        {
            private String binLabel;
            private String bin;
            private String qty;

            public String getBinLabel()
            {
                return binLabel;
            }

            public void setBinLabel(String binLabel)
            {
                this.binLabel = binLabel;
            }

            public String getBin()
            {
                return bin;
            }

            public void setBin(String bin)
            {
                this.bin = bin;
            }

            public String getQty()
            {
                return qty;
            }

            public void setQty(String qty)
            {
                this.qty = qty;
            }
        }
    }
}
