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

package de.znt.pac.util;

import de.znt.camstar.dto.base.CsResponse;
import de.znt.pac.TiConfig;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

public class CamstarUtils
{
    private static final Log _logger = LogFactory.getLog(CamstarUtils.class);

    /**
     * Validate if the camstar response error code is No Change Error
     *
     * @param response Camstar request response
     * @return boolean
     */
    public static boolean isNoChangeError(CsResponse response)
    {
        boolean isNoChangeError = false;
        //  No error
        if (response.getExceptionData() == null)
        {
            isNoChangeError = true;
            _logger.info("isNoChangeError: Response has no error, return " + isNoChangeError);
            return isNoChangeError;
        }

        //  No Change Error Code for service type is not defined
        String serviceType = response.getServiceType();
        String noChangeErrorCode = TiConfig.getCamstarNoChangeErrorCode(serviceType);
        if (noChangeErrorCode == null || noChangeErrorCode.length() == 0)
        {
            isNoChangeError = false;
            _logger.info("isNoChangeError: No Change error for service type " + serviceType + " is not defined, return " + isNoChangeError);
            return isNoChangeError;
        }

        //  Validate response error code
        String errorCode = response.getExceptionData().getErrorCode();
        if (errorCode != null)
        {
            if (noChangeErrorCode != null && noChangeErrorCode.trim().length() > 0)
            {
                if (!errorCode.equals(noChangeErrorCode))
                {
                    isNoChangeError = false;
                    _logger.info("isNoChangeError: Error code of service type " + serviceType + " '" + errorCode + "' is not NoChangeError , return " + isNoChangeError);
                    return isNoChangeError;
                }
                isNoChangeError = true;
                _logger.info("isNoChangeError: No change error with error code:" + errorCode + " for service type:" + serviceType + ", return " + isNoChangeError);
                return isNoChangeError;
            }
            else
            {
                isNoChangeError = false;
                _logger.info("isNoChangeError: No Change error for service type " + serviceType + " is not defined, return " + isNoChangeError);
                return isNoChangeError;
            }
        }

        _logger.info("isNoChangeError: return " + isNoChangeError);
        return isNoChangeError;
    }

}
