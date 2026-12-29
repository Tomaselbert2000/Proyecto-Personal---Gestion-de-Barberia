package com.service.implementation;

import com.dto.activity.RecentActivityDTO;
import com.enums.AppointmentStatus;
import com.enums.EventType;
import com.model.Appointment;
import com.model.Client;
import com.model.Employee;
import com.model.Product;
import com.repository.AppointmentRepository;
import com.repository.ClientRepository;
import com.repository.EmployeeRepository;
import com.repository.ProductRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class DashboardServiceImplTest {

    @Mock
    private ClientRepository clientRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private AppointmentRepository appointmentRepository;
    @InjectMocks
    private DashboardServiceImpl dashboardService;

    @Test
    @DisplayName("Debe consultar las siete fuentes de actividad cuando se invoca el log")
    void getRecentActivityLog_shouldQueryAllSevenSources_whenCalled() {

        dashboardService.getRecentActivityLog();

        verify(clientRepository).findTop5ByOrderByRegistrationDateDesc();
        verify(employeeRepository).findTop5ByOrderByHireDateDesc();
        verify(employeeRepository).findTop5ByTerminationDateIsNotNullOrderByTerminationDateDesc();
        verify(productRepository).findTop5ByOrderByCreationDateDesc();
        verify(appointmentRepository).findTop5ByOrderByRegistrationTimestampDesc();
        verify(appointmentRepository).findTop5ByCurrentStatusOrderByRegistrationTimestampDesc(AppointmentStatus.FINALIZADO);
        verify(appointmentRepository).findTop5ByCurrentStatusOrderByRegistrationTimestampDesc(AppointmentStatus.CANCELADO);
    }

    @Test
    @DisplayName("Debe retornar una lista vacía cuando todas las fuentes están vacías")
    void getRecentActivityLog_shouldReturnEmptyList_whenAllSourcesAreEmpty() {

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Debe retornar entradas ordenadas por timestamp descendente cuando hay datos de todas las fuentes")
    void getRecentActivityLog_shouldReturnEntriesSortedByTimestampDescending_whenDataFromAllSources() {

        when(clientRepository.findTop5ByOrderByRegistrationDateDesc())
                .thenReturn(List.of(buildClient(LocalDate.of(2026, 1, 5))));
        when(employeeRepository.findTop5ByOrderByHireDateDesc())
                .thenReturn(List.of(buildEmployee(LocalDate.of(2026, 2, 5))));
        when(productRepository.findTop5ByOrderByCreationDateDesc())
                .thenReturn(List.of(buildProduct(LocalDateTime.of(2026, 3, 5, 10, 0))));
        when(appointmentRepository.findTop5ByOrderByRegistrationTimestampDesc())
                .thenReturn(List.of(buildAppointmentWithModifiedDate(LocalDateTime.of(2026, 4, 5, 10, 0))));
        when(employeeRepository.findTop5ByTerminationDateIsNotNullOrderByTerminationDateDesc())
                .thenReturn(List.of(buildTerminatedEmployee(LocalDate.of(2026, 5, 5))));
        when(appointmentRepository.findTop5ByCurrentStatusOrderByRegistrationTimestampDesc(AppointmentStatus.FINALIZADO))
                .thenReturn(List.of(buildAppointmentWithModifiedDateAndStatus(AppointmentStatus.FINALIZADO, LocalDateTime.of(2026, 6, 5, 10, 0))));
        when(appointmentRepository.findTop5ByCurrentStatusOrderByRegistrationTimestampDesc(AppointmentStatus.CANCELADO))
                .thenReturn(List.of(buildAppointmentWithModifiedDateAndStatus(AppointmentStatus.CANCELADO, LocalDateTime.of(2026, 7, 5, 10, 0))));

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertEquals(
                List.of(
                        EventType.TURNO_CANCELADO,
                        EventType.TURNO_FINALIZADO,
                        EventType.EMPLEADO_DESVINCULADO,
                        EventType.NUEVO_TURNO,
                        EventType.NUEVO_PRODUCTO,
                        EventType.NUEVO_EMPLEADO,
                        EventType.NUEVO_CLIENTE),
                result.stream().map(RecentActivityDTO::getEventType).toList());
    }

    @Test
    @DisplayName("Debe limitar los resultados a veinticinco cuando hay más de veinticinco candidatas")
    void getRecentActivityLog_shouldLimitResultsToTopTwentyFive_whenMoreThanTwentyFiveCandidates() {

        List<Client> fiveClients = Stream.iterate(LocalDate.of(2026, 1, 1), date -> date.plusDays(1))
                .limit(5)
                .map(this::buildClient)
                .toList();

        List<Employee> fiveHiredEmployees = Stream.iterate(LocalDate.of(2026, 2, 1), date -> date.plusDays(1))
                .limit(5)
                .map(this::buildEmployee)
                .toList();

        List<Product> fiveProducts = Stream.iterate(LocalDate.of(2026, 3, 1), date -> date.plusDays(1))
                .limit(5)
                .map(date -> buildProduct(date.atStartOfDay()))
                .toList();

        List<Appointment> fiveNewAppointments = Stream.iterate(LocalDate.of(2026, 4, 1), date -> date.plusDays(1))
                .limit(5)
                .map(date -> buildAppointmentWithModifiedDate(date.atStartOfDay()))
                .toList();

        List<Employee> fiveTerminatedEmployees = Stream.iterate(LocalDate.of(2026, 5, 1), date -> date.plusDays(1))
                .limit(5)
                .map(this::buildTerminatedEmployee)
                .toList();

        List<Appointment> fiveCompletedAppointments = fiveNewAppointments.stream()
                .map(appointment -> buildAppointmentWithModifiedDateAndStatus(AppointmentStatus.FINALIZADO, appointment.getModifiedDate()))
                .toList();

        List<Appointment> fiveCanceledAppointments = fiveNewAppointments.stream()
                .map(appointment -> buildAppointmentWithModifiedDateAndStatus(AppointmentStatus.CANCELADO, appointment.getModifiedDate()))
                .toList();

        when(clientRepository.findTop5ByOrderByRegistrationDateDesc()).thenReturn(fiveClients);
        when(employeeRepository.findTop5ByOrderByHireDateDesc()).thenReturn(fiveHiredEmployees);
        when(productRepository.findTop5ByOrderByCreationDateDesc()).thenReturn(fiveProducts);
        when(appointmentRepository.findTop5ByOrderByRegistrationTimestampDesc()).thenReturn(fiveNewAppointments);
        when(employeeRepository.findTop5ByTerminationDateIsNotNullOrderByTerminationDateDesc()).thenReturn(fiveTerminatedEmployees);
        when(appointmentRepository.findTop5ByCurrentStatusOrderByRegistrationTimestampDesc(AppointmentStatus.FINALIZADO)).thenReturn(fiveCompletedAppointments);
        when(appointmentRepository.findTop5ByCurrentStatusOrderByRegistrationTimestampDesc(AppointmentStatus.CANCELADO)).thenReturn(fiveCanceledAppointments);

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertAll(
                () -> assertEquals(25, result.size()),
                () -> assertTrue(result.stream().noneMatch(dto -> dto.getEventType() == EventType.NUEVO_CLIENTE)),
                () -> assertTrue(result.stream().noneMatch(dto -> dto.getEventType() == EventType.NUEVO_EMPLEADO))
        );
    }

    @Test
    @DisplayName("Debe contener una entrada por cada fuente cuando todas las fuentes tienen datos")
    void getRecentActivityLog_shouldContainOneEntryPerSourceType_whenEachSourceHasData() {

        List<Client> clients = Stream.iterate(LocalDate.of(2026, 1, 1), date -> date.plusDays(1))
                .limit(2)
                .map(this::buildClient)
                .toList();
        List<Employee> hiredEmployees = Stream.iterate(LocalDate.of(2026, 2, 1), date -> date.plusDays(1))
                .limit(2)
                .map(this::buildEmployee)
                .toList();
        List<Product> products = Stream.iterate(LocalDate.of(2026, 3, 1), date -> date.plusDays(1))
                .limit(2)
                .map(date -> buildProduct(date.atStartOfDay()))
                .toList();
        List<Appointment> newAppointments = Stream.iterate(LocalDate.of(2026, 4, 1), date -> date.plusDays(1))
                .limit(2)
                .map(date -> buildAppointmentWithModifiedDate(date.atStartOfDay()))
                .toList();
        List<Employee> terminatedEmployees = Stream.iterate(LocalDate.of(2026, 5, 1), date -> date.plusDays(1))
                .limit(2)
                .map(this::buildTerminatedEmployee)
                .toList();
        List<Appointment> completedAppointments = newAppointments.stream()
                .map(appointment -> buildAppointmentWithModifiedDateAndStatus(AppointmentStatus.FINALIZADO, appointment.getModifiedDate()))
                .toList();
        List<Appointment> canceledAppointments = newAppointments.stream()
                .map(appointment -> buildAppointmentWithModifiedDateAndStatus(AppointmentStatus.CANCELADO, appointment.getModifiedDate()))
                .toList();

        when(clientRepository.findTop5ByOrderByRegistrationDateDesc()).thenReturn(clients);
        when(employeeRepository.findTop5ByOrderByHireDateDesc()).thenReturn(hiredEmployees);
        when(productRepository.findTop5ByOrderByCreationDateDesc()).thenReturn(products);
        when(appointmentRepository.findTop5ByOrderByRegistrationTimestampDesc()).thenReturn(newAppointments);
        when(employeeRepository.findTop5ByTerminationDateIsNotNullOrderByTerminationDateDesc()).thenReturn(terminatedEmployees);
        when(appointmentRepository.findTop5ByCurrentStatusOrderByRegistrationTimestampDesc(AppointmentStatus.FINALIZADO)).thenReturn(completedAppointments);
        when(appointmentRepository.findTop5ByCurrentStatusOrderByRegistrationTimestampDesc(AppointmentStatus.CANCELADO)).thenReturn(canceledAppointments);

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        Set<EventType> sourceTypes = result.stream()
                .map(RecentActivityDTO::getEventType)
                .collect(Collectors.toSet());

        assertEquals(
                Set.of(
                        EventType.NUEVO_CLIENTE,
                        EventType.NUEVO_EMPLEADO,
                        EventType.NUEVO_PRODUCTO,
                        EventType.NUEVO_TURNO,
                        EventType.EMPLEADO_DESVINCULADO,
                        EventType.TURNO_FINALIZADO,
                        EventType.TURNO_CANCELADO),
                sourceTypes);
    }

    @Test
    @DisplayName("Debe mapear el registro de un cliente nuevo con su evento, texto y timestamp de alta")
    void mapNewClientToRecentActivityDTO_shouldBuildDtoWithNewClientEventAndMidnightTimestamp_whenClientIsValid() {

        Client client = buildClient(LocalDate.of(2026, 1, 5));

        when(clientRepository.findTop5ByOrderByRegistrationDateDesc()).thenReturn(List.of(client));

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertEquals(1, result.size());

        RecentActivityDTO dto = result.getFirst();

        assertAll(
                () -> assertEquals(EventType.NUEVO_CLIENTE, dto.getEventType()),
                () -> assertEquals("Nuevo cliente registrado en el sistema Ana Perez", dto.getText()),
                () -> assertEquals(LocalDate.of(2026, 1, 5).atStartOfDay(), dto.getTimestamp())
        );
    }

    @Test
    @DisplayName("Debe mapear la contratación de un empleado con su evento, texto y timestamp de alta")
    void mapNewEmployeeToRecentActivityDTO_shouldBuildDtoWithNewEmployeeEventAndHireDateTimestamp_whenEmployeeIsValid() {

        Employee employee = buildEmployee(LocalDate.of(2026, 2, 5));

        when(employeeRepository.findTop5ByOrderByHireDateDesc()).thenReturn(List.of(employee));

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertEquals(1, result.size());

        RecentActivityDTO dto = result.getFirst();

        assertAll(
                () -> assertEquals(EventType.NUEVO_EMPLEADO, dto.getEventType()),
                () -> assertEquals("Contratación de nuevo empleado Beto Gomez", dto.getText()),
                () -> assertEquals(LocalDate.of(2026, 2, 5).atStartOfDay(), dto.getTimestamp())
        );
    }

    @Test
    @DisplayName("Debe mapear un producto nuevo con su evento, texto y fecha de creación sin medianoche")
    void mapNewProductToRecentActivityDTO_shouldBuildDtoWithNewProductEventAndCreationDateTimestamp_whenProductIsValid() {

        Product product = buildProduct(LocalDateTime.of(2026, 3, 5, 10, 0));

        when(productRepository.findTop5ByOrderByCreationDateDesc()).thenReturn(List.of(product));

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertEquals(1, result.size());

        RecentActivityDTO dto = result.getFirst();

        assertAll(
                () -> assertEquals(EventType.NUEVO_PRODUCTO, dto.getEventType()),
                () -> assertEquals("Un nuevo producto fue ingresado en stock Cera", dto.getText()),
                () -> assertEquals(LocalDateTime.of(2026, 3, 5, 10, 0), dto.getTimestamp())
        );
    }

    @Test
    @DisplayName("Debe mapear un turno nuevo con su evento, texto y fecha de modificación")
    void mapNewAppointmentToRecentActivityDTO_shouldBuildDtoWithNewAppointmentEventAndModifiedDateTimestamp_whenAppointmentIsValid() {

        Appointment appointment = buildAppointmentWithModifiedDate(LocalDateTime.of(2026, 4, 5, 10, 0));

        when(appointmentRepository.findTop5ByOrderByRegistrationTimestampDesc()).thenReturn(List.of(appointment));

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertEquals(1, result.size());

        RecentActivityDTO dto = result.getFirst();

        assertAll(
                () -> assertEquals(EventType.NUEVO_TURNO, dto.getEventType()),
                () -> assertEquals("Se ha agendado un nuevo turno Ana Beto", dto.getText()),
                () -> assertEquals(LocalDateTime.of(2026, 4, 5, 10, 0), dto.getTimestamp())
        );
    }

    @Test
    @DisplayName("Debe mapear un empleado desvinculado con su evento, texto y fecha de desvinculación")
    void mapTerminatedEmployeeToRecentActivityDTO_shouldBuildDtoWithTerminatedEmployeeEventAndTerminationDateTimestamp_whenEmployeeIsValid() {

        Employee employee = buildTerminatedEmployee(LocalDate.of(2026, 5, 5));

        when(employeeRepository.findTop5ByTerminationDateIsNotNullOrderByTerminationDateDesc()).thenReturn(List.of(employee));

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertEquals(1, result.size());

        RecentActivityDTO dto = result.getFirst();

        assertAll(
                () -> assertEquals(EventType.EMPLEADO_DESVINCULADO, dto.getEventType()),
                () -> assertEquals("Un empleado fue desvinculado recientemente Carla Lopez", dto.getText()),
                () -> assertEquals(LocalDate.of(2026, 5, 5).atStartOfDay(), dto.getTimestamp())
        );
    }

    @Test
    @DisplayName("Debe mapear un turno finalizado con su evento, texto y fecha de modificación")
    void mapCompletedAppointmentToRecentActivityDTO_shouldBuildDtoWithCompletedAppointmentEventAndModifiedDateTimestamp_whenAppointmentIsValid() {

        Appointment appointment = buildAppointmentWithModifiedDateAndStatus(AppointmentStatus.FINALIZADO, LocalDateTime.of(2026, 6, 5, 10, 0));

        when(appointmentRepository.findTop5ByCurrentStatusOrderByRegistrationTimestampDesc(AppointmentStatus.FINALIZADO)).thenReturn(List.of(appointment));

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertEquals(1, result.size());

        RecentActivityDTO dto = result.getFirst();

        assertAll(
                () -> assertEquals(EventType.TURNO_FINALIZADO, dto.getEventType()),
                () -> assertEquals("Turno completado recientemente Ana Beto", dto.getText()),
                () -> assertEquals(LocalDateTime.of(2026, 6, 5, 10, 0), dto.getTimestamp())
        );
    }

    @Test
    @DisplayName("Debe mapear un turno cancelado con su evento, texto y fecha de modificación")
    void mapCanceledAppointmentToRecentActivityDTO_shouldBuildDtoWithCanceledAppointmentEventAndModifiedDateTimestamp_whenAppointmentIsValid() {

        Appointment appointment = buildAppointmentWithModifiedDateAndStatus(AppointmentStatus.CANCELADO, LocalDateTime.of(2026, 7, 5, 10, 0));

        when(appointmentRepository.findTop5ByOrderByRegistrationTimestampDesc()).thenReturn(List.of());
        when(appointmentRepository.findTop5ByCurrentStatusOrderByRegistrationTimestampDesc(AppointmentStatus.FINALIZADO)).thenReturn(List.of());
        when(appointmentRepository.findTop5ByCurrentStatusOrderByRegistrationTimestampDesc(AppointmentStatus.CANCELADO)).thenReturn(List.of(appointment));

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertEquals(1, result.size());

        RecentActivityDTO dto = result.getFirst();

        assertAll(
                () -> assertEquals(EventType.TURNO_CANCELADO, dto.getEventType()),
                () -> assertEquals("Turno cancelado recientemente Ana Beto", dto.getText()),
                () -> assertEquals(LocalDateTime.of(2026, 7, 5, 10, 0), dto.getTimestamp())
        );
    }

    @Test
    @DisplayName("Debe usar el nombre del cliente registrado cuando el turno tiene cliente asignado")
    void resolveClientFirstName_shouldUseRegisteredClientFirstName_whenAppointmentHasClient() {

        Appointment appointment = buildAppointmentWithModifiedDate(LocalDateTime.of(2026, 4, 5, 10, 0));

        when(appointmentRepository.findTop5ByOrderByRegistrationTimestampDesc()).thenReturn(List.of(appointment));

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertEquals(1, result.size());

        RecentActivityDTO dto = result.getFirst();

        assertAll(
                () -> assertEquals(EventType.NUEVO_TURNO, dto.getEventType()),
                () -> assertEquals("Se ha agendado un nuevo turno Ana Beto", dto.getText()),
                () -> assertEquals(LocalDateTime.of(2026, 4, 5, 10, 0), dto.getTimestamp())
        );
    }

    @Test
    @DisplayName("Debe usar el nombre del invitado cuando el turno no tiene cliente registrado")
    void resolveClientFirstName_shouldUseGuestFirstName_whenAppointmentHasNoClient() {

        Appointment appointment = Appointment.builder()
                .employee(buildEmployee(LocalDate.of(2026, 2, 5)))
                .guestFirstName("Juan")
                .modifiedDate(LocalDateTime.of(2026, 4, 5, 10, 0))
                .build();

        when(appointmentRepository.findTop5ByOrderByRegistrationTimestampDesc()).thenReturn(List.of(appointment));

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertEquals(1, result.size());

        RecentActivityDTO dto = result.getFirst();

        assertAll(
                () -> assertEquals(EventType.NUEVO_TURNO, dto.getEventType()),
                () -> assertEquals("Se ha agendado un nuevo turno Juan Beto", dto.getText()),
                () -> assertEquals(LocalDateTime.of(2026, 4, 5, 10, 0), dto.getTimestamp())
        );
    }

    @Test
    @DisplayName("Debe retornar cadena vacía cuando el turno no tiene cliente ni invitado")
    void resolveClientFirstName_shouldReturnEmptyString_whenAppointmentHasNoClientAndNoGuest() {

        Appointment appointment = Appointment.builder()
                .employee(buildEmployee(LocalDate.of(2026, 2, 5)))
                .modifiedDate(LocalDateTime.of(2026, 4, 5, 10, 0))
                .build();

        when(appointmentRepository.findTop5ByOrderByRegistrationTimestampDesc()).thenReturn(List.of(appointment));

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertEquals(1, result.size());

        RecentActivityDTO dto = result.getFirst();

        assertAll(
                () -> assertEquals(EventType.NUEVO_TURNO, dto.getEventType()),
                () -> assertEquals("Se ha agendado un nuevo turno  Beto", dto.getText()),
                () -> assertEquals(LocalDateTime.of(2026, 4, 5, 10, 0), dto.getTimestamp())
        );
    }

    @Test
    @DisplayName("Debe omitir los elementos nulos cuando un repositorio retorna una lista con elementos nulos")
    void getRecentActivityLog_shouldOmitNullElements_whenRepositoryReturnsListContainingNull() {

        when(clientRepository.findTop5ByOrderByRegistrationDateDesc()).thenReturn(Stream.of((Client) null).toList());

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Debe lanzar NullPointerException cuando el cliente tiene fecha de registro nula")
    void getRecentActivityLog_shouldThrowNullPointerException_whenClientHasNullRegistrationDate() {

        when(clientRepository.findTop5ByOrderByRegistrationDateDesc()).thenReturn(List.of(buildClient(null)));

        assertThrows(NullPointerException.class, () -> dashboardService.getRecentActivityLog());
    }

    @Test
    @DisplayName("Debe lanzar NullPointerException cuando el turno tiene empleado nulo")
    void getRecentActivityLog_shouldThrowNullPointerException_whenAppointmentHasNullEmployee() {

        Appointment appointment = Appointment.builder()
                .client(buildClient(LocalDate.of(2026, 2, 5)))
                .modifiedDate(LocalDateTime.of(2026, 4, 5, 10, 0))
                .build();

        when(appointmentRepository.findTop5ByOrderByRegistrationTimestampDesc()).thenReturn(List.of(appointment));

        assertThrows(NullPointerException.class, () -> dashboardService.getRecentActivityLog());
    }

    @Test
    @DisplayName("Debe incluir el literal null en el texto cuando el apellido del cliente es nulo")
    void getRecentActivityLog_shouldIncludeLiteralNullInText_whenClientLastNameIsNull() {

        Client client = buildClient(LocalDate.of(2026, 1, 5));
        client.setLastName(null);

        when(clientRepository.findTop5ByOrderByRegistrationDateDesc()).thenReturn(List.of(client));

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertEquals(1, result.size());

        RecentActivityDTO dto = result.getFirst();

        assertAll(
                () -> assertEquals(EventType.NUEVO_CLIENTE, dto.getEventType()),
                () -> assertEquals("Nuevo cliente registrado en el sistema Ana null", dto.getText()),
                () -> assertEquals(LocalDate.of(2026, 1, 5).atStartOfDay(), dto.getTimestamp())
        );
    }

    @Test
    @DisplayName("Debe conservar entradas adyacentes cuando los timestamps están empatados")
    void getRecentActivityLog_shouldKeepEntriesAdjacent_whenTimestampsAreTied() {

        Appointment latestAppointment = buildAppointmentWithModifiedDate(LocalDateTime.of(2026, 7, 1, 10, 0));

        Appointment firstTiedAppointment = Appointment.builder()
                .client(Client.builder().firstName("Luis").lastName("Ruiz").registrationDate(LocalDate.of(2026, 1, 5)).build())
                .employee(buildEmployee(LocalDate.of(2026, 2, 5)))
                .modifiedDate(LocalDateTime.of(2026, 6, 1, 10, 0))
                .build();

        Appointment oldestAppointment = Appointment.builder()
                .client(Client.builder().firstName("Carla").lastName("Lopez").registrationDate(LocalDate.of(2026, 1, 5)).build())
                .employee(buildEmployee(LocalDate.of(2026, 2, 5)))
                .modifiedDate(LocalDateTime.of(2026, 5, 1, 10, 0))
                .build();

        Appointment secondTiedAppointment = Appointment.builder()
                .client(Client.builder().firstName("Diego").lastName("Sosa").registrationDate(LocalDate.of(2026, 1, 5)).build())
                .employee(buildEmployee(LocalDate.of(2026, 2, 5)))
                .modifiedDate(LocalDateTime.of(2026, 6, 1, 10, 0))
                .build();

        when(appointmentRepository.findTop5ByOrderByRegistrationTimestampDesc()).thenReturn(List.of(latestAppointment, firstTiedAppointment, oldestAppointment, secondTiedAppointment));

        List<RecentActivityDTO> result = dashboardService.getRecentActivityLog();

        assertEquals(4, result.size());

        assertAll(
                () -> assertEquals(LocalDateTime.of(2026, 7, 1, 10, 0), result.getFirst().getTimestamp()),
                () -> assertEquals(LocalDateTime.of(2026, 6, 1, 10, 0), result.get(1).getTimestamp()),
                () -> assertEquals(LocalDateTime.of(2026, 6, 1, 10, 0), result.get(2).getTimestamp()),
                () -> assertEquals(LocalDateTime.of(2026, 5, 1, 10, 0), result.get(3).getTimestamp()),
                () -> assertEquals("Se ha agendado un nuevo turno Ana Beto", result.getFirst().getText()),
                () -> assertEquals("Se ha agendado un nuevo turno Luis Beto", result.get(1).getText()),
                () -> assertEquals("Se ha agendado un nuevo turno Diego Beto", result.get(2).getText()),
                () -> assertEquals("Se ha agendado un nuevo turno Carla Beto", result.get(3).getText())
        );
    }

    private Client buildClient(LocalDate registrationDate) {

        return Client.builder()
                .firstName("Ana")
                .lastName("Perez")
                .registrationDate(registrationDate)
                .build();
    }

    private Employee buildEmployee(LocalDate hireDate) {

        return Employee.builder()
                .firstName("Beto")
                .lastName("Gomez")
                .hireDate(hireDate)
                .build();
    }

    private Employee buildTerminatedEmployee(LocalDate terminationDate) {

        return Employee.builder()
                .firstName("Carla")
                .lastName("Lopez")
                .hireDate(terminationDate.minusYears(1))
                .terminationDate(terminationDate)
                .build();
    }

    private Product buildProduct(LocalDateTime creationDate) {

        return Product.builder()
                .name("Cera")
                .creationDate(creationDate)
                .build();
    }

    private Appointment buildAppointmentWithModifiedDate(LocalDateTime modifiedDate) {

        return Appointment.builder()
                .client(buildClient(LocalDate.of(2026, 1, 5)))
                .employee(buildEmployee(LocalDate.of(2026, 2, 5)))
                .modifiedDate(modifiedDate)
                .build();
    }

    private Appointment buildAppointmentWithModifiedDateAndStatus(AppointmentStatus status, LocalDateTime modifiedDate) {

        Appointment appointment = buildAppointmentWithModifiedDate(modifiedDate);
        appointment.setCurrentStatus(status);

        return appointment;
    }
}