package de.znt.services.kafka;

import de.znt.pac.KafkaConstant;
import java.util.Properties;

public class AdminClientSetting {
    private String _bootstrapServers;
    private String _securityProtocol;
    private String _saslMechanism;
    private String _saslJaasConfig;

    public void setSecurityProtocol(String securityProtocol)
    {
        //Valid values are: PLAINTEXT, SSL, SASL_PLAINTEXT, SASL_SSL.
        _securityProtocol = securityProtocol;
    }
    public void setSaslMechanism(String saslMechanism)
    {
        _saslMechanism = saslMechanism;
    }

    public void setSaslJaasConfig(String saslJaasConfig)
    {
        _saslJaasConfig = saslJaasConfig;
    }
    public void setBootstrapServers(String bootstrapServers)
    {
        _bootstrapServers = bootstrapServers;
    }
    public Properties getProperties()
    {
        Properties config = new Properties();
        config.put(KafkaConstant.BOOTSTRAP_SERVERS, _bootstrapServers);
        config.put(KafkaConstant.SECURITY_PROTOCOL, _securityProtocol);
        config.put(KafkaConstant.SASL_MECHANISM, _saslMechanism);
        config.put(KafkaConstant.SASL_JAAS_CONFIG, _saslJaasConfig);
        return config;
    }
}
