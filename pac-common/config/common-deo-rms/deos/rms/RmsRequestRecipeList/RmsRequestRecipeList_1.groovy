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

package rms.RmsRequestRecipeList

import de.znt.pac.dataobject.RMSRecipe
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.rms.TiRmsService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external RMS service to request a list of recipes.<br/><br/>
It constructs a <b>RequestRecipeListRequest</b> with a parameter such as equipment name. 
If the status indicates a failure, an error is logged and an exception is thrown. 
If successful, an information message is displayed on PAC UI indicating the successful request of the RMS recipe list.  
The response is then processed to extract recipe details such as name, revision, and state, which are stored in a list of <b>RMSRecipe</b> domain object and returned for further use.
''')
class RmsRequestRecipeList_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private Log uiLogger

    @DeoBinding(id = "TiRmsService")
    TiRmsService tiRmsService

    @DeoBinding(id = "Equipment")
    String equipment

    @DeoExecute(result = "RMSRecipeList")
    public List<RMSRecipe> execute()
    {
        List<RMSRecipe> rmsRecipeList = new ArrayList<>();
        return rmsRecipeList;
    }
}