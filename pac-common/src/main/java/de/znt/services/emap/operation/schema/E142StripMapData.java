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

package de.znt.services.emap.operation.schema;

import org.w3c.dom.Element;

import java.util.ArrayList;
import java.util.List;

public class E142StripMapData
{
    private List<Layout> layouts;
    private List<SubstrateMap> substrateMaps;

    public List<Layout> getLayouts()
    {
        return layouts;
    }

    public void setLayouts(List<Layout> layouts)
    {
        this.layouts = layouts;
    }

    public List<SubstrateMap> getSubstrateMaps()
    {
        return substrateMaps;
    }

    public void setSubstrateMaps(List<SubstrateMap> substrateMaps)
    {
        this.substrateMaps = substrateMaps;
    }

    public static class Layout
    {
        private String layoutId;
        private String defaultUnits;
        private Dimension dimension;

        public String getLayoutId()
        {
            return layoutId;
        }

        public void setLayoutId(String layoutId)
        {
            this.layoutId = layoutId;
        }

        public String getDefaultUnits()
        {
            return defaultUnits;
        }

        public void setDefaultUnits(String defaultUnits)
        {
            this.defaultUnits = defaultUnits;
        }

        public Dimension getDimension()
        {
            return dimension;
        }

        public void setDimension(Dimension dimension)
        {
            this.dimension = dimension;
        }
    }

    public static class Dimension
    {
        private String dimensionX;
        private String dimensionY;

        public Dimension(Element dimensionElement)
        {
            dimensionX = dimensionElement.getAttribute("X");
            dimensionY = dimensionElement.getAttribute("Y");
        }

        public String getDimensionX()
        {
            return dimensionX;
        }

        public void setDimensionX(String dimensionX)
        {
            this.dimensionX = dimensionX;
        }

        public String getDimensionY()
        {
            return dimensionY;
        }

        public void setDimensionY(String dimensionY)
        {
            this.dimensionY = dimensionY;
        }
    }

    public static class SubstrateMap
    {
        private String substrateType;
        private String substrateId;
        private String layoutSpecifier;
        private String substrateSide;
        private String orientation;
        private String originLocation;
        private Overlay overlay;

        public String getSubstrateType()
        {
            return substrateType;
        }

        public void setSubstrateType(String substrateType)
        {
            this.substrateType = substrateType;
        }

        public String getSubstrateId()
        {
            return substrateId;
        }

        public void setSubstrateId(String substrateId)
        {
            this.substrateId = substrateId;
        }

        public String getLayoutSpecifier()
        {
            return layoutSpecifier;
        }

        public void setLayoutSpecifier(String layoutSpecifier)
        {
            this.layoutSpecifier = layoutSpecifier;
        }

        public String getSubstrateSide()
        {
            return substrateSide;
        }

        public void setSubstrateSide(String substrateSide)
        {
            this.substrateSide = substrateSide;
        }

        public String getOrientation()
        {
            return orientation;
        }

        public void setOrientation(String orientation)
        {
            this.orientation = orientation;
        }

        public String getOriginLocation()
        {
            return originLocation;
        }

        public void setOriginLocation(String originLocation)
        {
            this.originLocation = originLocation;
        }

        public Overlay getOverlay()
        {
            return overlay;
        }

        public void setOverlay(Overlay overlay)
        {
            this.overlay = overlay;
        }
    }

    public static class Overlay
    {
        private String mapName;
        private String mapVersion;
        private BinCodeMap binCodeMap;

        public String getMapName()
        {
            return mapName;
        }

        public void setMapName(String mapName)
        {
            this.mapName = mapName;
        }

        public String getMapVersion()
        {
            return mapVersion;
        }

        public void setMapVersion(String mapVersion)
        {
            this.mapVersion = mapVersion;
        }

        public BinCodeMap getBinCodeMap()
        {
            return binCodeMap;
        }

        public void setBinCodeMap(BinCodeMap binCodeMap)
        {
            this.binCodeMap = binCodeMap;
        }
    }

    public static class BinCodeMap
    {
        private String binType;
        private String nullBin;
        private String mapType;
        private List<BinCode> binCodes;

        public String getBinType()
        {
            return binType;
        }

        public void setBinType(String binType)
        {
            this.binType = binType;
        }

        public String getNullBin()
        {
            return nullBin;
        }

        public void setNullBin(String nullBin)
        {
            this.nullBin = nullBin;
        }

        public String getMapType()
        {
            return mapType;
        }

        public void setMapType(String mapType)
        {
            this.mapType = mapType;
        }

        public List<BinCode> getBinCodes()
        {
            return binCodes;
        }

        public void setBinCodes(List<BinCode> binCodes)
        {
            this.binCodes = binCodes;
        }
    }

    public static class BinCode
    {
        private String binCode;

        public String getBinCode()
        {
            return binCode;
        }

        public void setBinCode(String binCode)
        {
            this.binCode = binCode;
        }

        public List<String> getBinCodeList()
        {
            List<String> binCodeList = new ArrayList<>();
            int cellLength = 4;
            int numOfCells = binCode.length() / cellLength;

            for (int i = 0; i < numOfCells; i++)
            {
                int startIndex = i * cellLength;
                int endIndex = startIndex + cellLength;
                Integer decimalValue = Integer.parseInt(binCode.substring(startIndex, endIndex), 16);
                binCodeList.add(decimalValue.toString());
            }

            return binCodeList;
        }
    }
}
