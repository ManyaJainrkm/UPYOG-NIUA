package org.egov.wf.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;

import org.egov.wf.config.WorkflowConfig;
import org.egov.wf.producer.Producer;
import org.egov.wf.repository.BusinessServiceRepository;
import org.egov.wf.web.models.BusinessService;
import org.egov.wf.web.models.BusinessServiceSearchCriteria;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * A new business service is written through Kafka, so a search right after create can find nothing yet.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = BusinessMasterServiceCacheTest.CacheConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BusinessMasterServiceCacheTest {

    @Configuration
    @EnableCaching(proxyTargetClass = true)
    @Import(BusinessMasterService.class)
    static class CacheConfig {
        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager();
        }
    }

    @Autowired
    private BusinessMasterService businessMasterService;

    @MockBean
    private BusinessServiceRepository repository;

    @MockBean
    private EnrichmentService enrichmentService;

    @MockBean
    private MDMSService mdmsService;

    @MockBean
    private Producer producer;

    @MockBean
    private WorkflowConfig workflowConfig;

    private final List<BusinessService> found = Collections.singletonList(new BusinessService());

    @Test
    void emptySearchIsNotCached() {
        when(repository.getBusinessServices(any())).thenReturn(Collections.emptyList()).thenReturn(found);

        assertTrue(businessMasterService.search(criteria()).isEmpty());
        assertEquals(found, businessMasterService.search(criteria()));
    }

    @Test
    void foundBusinessServiceIsCached() {
        when(repository.getBusinessServices(any())).thenReturn(found);

        businessMasterService.search(criteria());
        businessMasterService.search(criteria());

        verify(repository, times(1)).getBusinessServices(any());
    }

    private BusinessServiceSearchCriteria criteria() {
        BusinessServiceSearchCriteria criteria = new BusinessServiceSearchCriteria();
        criteria.setTenantId("pg");
        criteria.setBusinessServices(Collections.singletonList("PGR"));
        return criteria;
    }
}
