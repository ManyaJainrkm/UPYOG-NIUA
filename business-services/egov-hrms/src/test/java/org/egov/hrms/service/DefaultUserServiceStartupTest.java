package org.egov.hrms.service;

import org.egov.hrms.config.PropertiesManager;
import org.egov.hrms.repository.RestCallRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.LinkedHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DefaultUserServiceStartupTest {

	@Mock
	private PropertiesManager propertiesManager;

	@Mock
	private RestCallRepository restCallRepository;

	@InjectMocks
	private DefaultUserService userService;

	@BeforeEach
	void setUp() {
		lenient().when(propertiesManager.getUserHost()).thenReturn("http://user");
		lenient().when(propertiesManager.getUserSearchEndpoint()).thenReturn("/_search");
		lenient().when(propertiesManager.getUserCreateEndpoint()).thenReturn("/_create");
		lenient().when(propertiesManager.getStateLevelTenantId()).thenReturn("pg");
	}

	@Test
	void firstStartCreatesTheSystemUserAndUsesItsUuid() {
		reply("/_search", users());
		reply("/_create", users("created"));

		userService.initalizeSystemuser();

		assertEquals("created", systemUserUuid());
	}

	@Test
	void laterStartsUseTheExistingSystemUser() {
		reply("/_search", users("existing"));

		userService.initalizeSystemuser();

		assertEquals("existing", systemUserUuid());
		verify(restCallRepository, never()).fetchResult(argThat(uri -> uri != null && uri.toString().endsWith("/_create")), any());
	}

	private void reply(String endpoint, Object response) {
		lenient().when(restCallRepository.fetchResult(argThat(uri -> uri != null && uri.toString().endsWith(endpoint)), any()))
				.thenReturn(response);
	}

	private Object systemUserUuid() {
		return ReflectionTestUtils.getField(userService, "internalMicroserviceRoleUuid");
	}

	private static LinkedHashMap<String, Object> users(String... uuids) {
		LinkedHashMap<String, Object> response = new LinkedHashMap<>();
		response.put("user", Arrays.stream(uuids).map(uuid -> {
			LinkedHashMap<String, Object> user = new LinkedHashMap<>();
			user.put("uuid", uuid);
			return user;
		}).toList());
		return response;
	}
}
