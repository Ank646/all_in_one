package system.ReloadKafkaMappingCache

import com.ti.pac.KafkaMappingCache
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoExecute
import groovy.transform.CompileStatic
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

@CompileStatic
@Deo(description = '''
    This is to be used in System/Configuration/Changed & System/Configuration/ModelingChanged
    to reload event report mapping definitions cache for Kafka Event Publish function.
''')
class ReloadKafkaMappingCache_1 {

    private Logger log = LogManager.getLogger(getClass())

    @DeoExecute
    void execute() {
        log.info("Start reloading KafkaMappingCache")
        def kafkaMappingCache = KafkaMappingCache.getInstance()
        kafkaMappingCache.reloadAll()
        log.info("Finished reloading KafkaMappingCache")
    }

}
