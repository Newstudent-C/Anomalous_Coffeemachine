package com.coffee.anomaly.controller;

import com.coffee.anomaly.entity.Discovery;
import com.coffee.anomaly.entity.Liquid;
import com.coffee.anomaly.entity.User;
import com.coffee.anomaly.repository.DiscoveryRepository;
import com.coffee.anomaly.repository.LiquidRepository;
import com.coffee.anomaly.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MachineControllerTest {

    @Mock
    private LiquidRepository liquidRepository;

    @Mock
    private DiscoveryRepository discoveryRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private MachineController machineController;

    private User testUser;
    private Liquid testLiquid;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .password("hashedpass")
                .role("ROLE_USER")
                .build();

        testLiquid = Liquid.builder()
                .id(1L)
                .code(1)
                .name("Кава")
                .category("Напої")
                .fact("Кава — другий найпопулярніший напій у світі після води")
                .hint("Ранковий напій")
                .aliases("кофе")
                .build();

        SecurityContextHolder.setContext(securityContext);
        when(securityContext.getAuthentication()).thenReturn(authentication);
    }

    @Test
    void pourNewLiquid_Success() {
        when(authentication.getName()).thenReturn("testuser");
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(liquidRepository.findByNameIgnoreCase("Кава")).thenReturn(Optional.of(testLiquid));
        when(discoveryRepository.existsByUserAndLiquid(testUser, testLiquid)).thenReturn(false);
        when(discoveryRepository.countByUser(testUser)).thenReturn(1L);
        List<Object[]> categoryData = new ArrayList<>();
        categoryData.add(new Object[]{"Напої", 1L});
        when(discoveryRepository.countByUserGroupedByCategory(testUser)).thenReturn(categoryData);

        Map<String, Object> body = Map.of("name", "Кава");
        ResponseEntity<?> response = machineController.pour(body);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<?, ?> responseBody = (Map<?, ?>) response.getBody();
        assertEquals("Кава", responseBody.get("name"));
        assertEquals(false, responseBody.get("alreadyKnown"));
        assertNotNull(responseBody.get("fact"));
        List<?> achievements = (List<?>) responseBody.get("newAchievements");
        assertTrue(achievements.contains("Перший ковток"));

        verify(discoveryRepository).save(any(Discovery.class));
        verify(discoveryRepository).flush();
    }

    @Test
    void pourAlreadyDiscovered_ReturnsAlreadyKnown() {
        when(authentication.getName()).thenReturn("testuser");
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(liquidRepository.findByNameIgnoreCase("Кава")).thenReturn(Optional.of(testLiquid));
        when(discoveryRepository.existsByUserAndLiquid(testUser, testLiquid)).thenReturn(true);
        when(discoveryRepository.countByUser(testUser)).thenReturn(5L);
        List<Object[]> categoryData = new ArrayList<>();
        categoryData.add(new Object[]{"Напої", 5L});
        when(discoveryRepository.countByUserGroupedByCategory(testUser)).thenReturn(categoryData);

        Map<String, Object> body = Map.of("name", "Кава");
        ResponseEntity<?> response = machineController.pour(body);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<?, ?> responseBody = (Map<?, ?>) response.getBody();
        assertEquals(true, responseBody.get("alreadyKnown"));
        List<?> achievements = (List<?>) responseBody.get("newAchievements");
        assertTrue(achievements.isEmpty());

        verify(discoveryRepository, never()).save(any());
    }

    @Test
    void pourUnknownLiquid_Returns404() {
        when(authentication.getName()).thenReturn("testuser");
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(liquidRepository.findByNameIgnoreCase("НевідомаРечовина")).thenReturn(Optional.empty());
        when(liquidRepository.searchByAlias("НевідомаРечовина")).thenReturn(Collections.emptyList());

        Map<String, Object> body = Map.of("name", "НевідомаРечовина");
        ResponseEntity<?> response = machineController.pour(body);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void pourWithoutAuth_Returns401() {
        when(authentication.getName()).thenReturn("anonymousUser");

        Map<String, Object> body = Map.of("name", "Кава");
        ResponseEntity<?> response = machineController.pour(body);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    void pourEmptyName_ReturnsBadRequest() {
        when(authentication.getName()).thenReturn("testuser");
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

        Map<String, Object> body = Map.of("name", "   ");
        ResponseEntity<?> response = machineController.pour(body);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void pourTooLongName_ReturnsBadRequest() {
        when(authentication.getName()).thenReturn("testuser");
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

        String longName = "a".repeat(101);
        Map<String, Object> body = Map.of("name", longName);
        ResponseEntity<?> response = machineController.pour(body);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void pourByAlias_Success() {
        when(authentication.getName()).thenReturn("testuser");
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(liquidRepository.findByNameIgnoreCase("кофе")).thenReturn(Optional.empty());
        when(liquidRepository.searchByAlias("кофе")).thenReturn(List.of(testLiquid));
        when(discoveryRepository.existsByUserAndLiquid(testUser, testLiquid)).thenReturn(false);
        when(discoveryRepository.countByUser(testUser)).thenReturn(1L);
        List<Object[]> categoryData = new ArrayList<>();
        categoryData.add(new Object[]{"Напої", 1L});
        when(discoveryRepository.countByUserGroupedByCategory(testUser)).thenReturn(categoryData);

        Map<String, Object> body = Map.of("name", "кофе");
        ResponseEntity<?> response = machineController.pour(body);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<?, ?> responseBody = (Map<?, ?>) response.getBody();
        assertEquals("Кава", responseBody.get("name"));
    }

    @Test
    void achievementDegustator_At10Discoveries() {
        when(authentication.getName()).thenReturn("testuser");
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(liquidRepository.findByNameIgnoreCase("Кава")).thenReturn(Optional.of(testLiquid));
        when(discoveryRepository.existsByUserAndLiquid(testUser, testLiquid)).thenReturn(false);
        when(discoveryRepository.countByUser(testUser)).thenReturn(10L);
        List<Object[]> categoryData = new ArrayList<>();
        categoryData.add(new Object[]{"Напої", 10L});
        when(discoveryRepository.countByUserGroupedByCategory(testUser)).thenReturn(categoryData);

        Map<String, Object> body = Map.of("name", "Кава");
        ResponseEntity<?> response = machineController.pour(body);

        Map<?, ?> responseBody = (Map<?, ?>) response.getBody();
        List<?> achievements = (List<?>) responseBody.get("newAchievements");
        assertTrue(achievements.contains("Дегустатор"));
    }

    @Test
    void achievementKavoman_At20Drinks() {
        when(authentication.getName()).thenReturn("testuser");
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(liquidRepository.findByNameIgnoreCase("Кава")).thenReturn(Optional.of(testLiquid));
        when(discoveryRepository.existsByUserAndLiquid(testUser, testLiquid)).thenReturn(false);
        when(discoveryRepository.countByUser(testUser)).thenReturn(20L);
        List<Object[]> categoryData = new ArrayList<>();
        categoryData.add(new Object[]{"Напої", 20L});
        when(discoveryRepository.countByUserGroupedByCategory(testUser)).thenReturn(categoryData);

        Map<String, Object> body = Map.of("name", "Кава");
        ResponseEntity<?> response = machineController.pour(body);

        Map<?, ?> responseBody = (Map<?, ?>) response.getBody();
        List<?> achievements = (List<?>) responseBody.get("newAchievements");
        assertTrue(achievements.contains("Кавоман"));
    }

    @Test
    void getLiquids_FiltersDiscovered() {
        when(authentication.getName()).thenReturn("testuser");
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        
        Discovery discovery = Discovery.builder()
                .id(1L)
                .user(testUser)
                .liquid(testLiquid)
                .build();
        when(discoveryRepository.findByUserOrderByDiscoveredAtDesc(testUser)).thenReturn(List.of(discovery));

        Liquid liquid2 = Liquid.builder().id(2L).name("Чай").category("Напої").hint("Гарячий напій").build();
        when(liquidRepository.findAll()).thenReturn(List.of(testLiquid, liquid2));

        ResponseEntity<?> response = machineController.getLiquids();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<?> liquids = (List<?>) response.getBody();
        assertEquals(1, liquids.size());
        Map<?, ?> first = (Map<?, ?>) liquids.get(0);
        assertEquals(2L, first.get("id"));
        assertFalse(first.containsKey("name"));
    }
}
