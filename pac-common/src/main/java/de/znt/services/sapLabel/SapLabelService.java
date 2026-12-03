package de.znt.services.sapLabel;

import de.znt.services.base.ExternalService;
import de.znt.services.base.ServiceException;
import de.znt.services.sapLabel.operation.schema.*;

public interface SapLabelService
        extends ExternalService
{
    public LotStcResponse GetSTCFromLot (LotStc request)
            throws ServiceException;
    public StcLabelResponse GetSTCLabel (StcLabel request)
            throws ServiceException;
    public LotSuffixResponse GetLotSuffix (LotSuffix request)
            throws ServiceException;
}
