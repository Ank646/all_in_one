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

package de.znt.pac;

public class EquipmentParameters
    implements ParameterName
{
    public enum CarrierReport
    {
        PORT_ID("PortID"),
        CARRIER_ID("CarrierID"),
        CARRIER_ID_STATUS("CarrierIDStatus"),
        CARRIER_LOCATION_ID("CarrierLocationID"),
        PORT1_CARRIER_PRESENT("Port1CarrierPresent"),
        PORT2_CARRIER_PRESENT("Port2CarrierPresent");

        private final       String _parameterName;
        public static final String REPORT_NAME = "CarrierReport";

        CarrierReport(String name)
        {
            _parameterName = name;
        }

        @Override
        public String toString()
        {
            return _parameterName;
        }
    }

}
