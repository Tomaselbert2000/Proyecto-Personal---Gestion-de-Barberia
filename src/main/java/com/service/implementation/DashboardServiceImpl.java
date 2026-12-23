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
import com.service.interfaces.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;

import static com.presentation.constants.ControllerConstants.DashboardControllerConstants.*;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final ClientRepository clientRepository;
    private final EmployeeRepository employeeRepository;
    private final ProductRepository productRepository;
    private final AppointmentRepository appointmentRepository;

    @Override
    public List<RecentActivityDTO> getRecentActivityLog() {

        List<Client> latestFiveRegisteredClients = clientRepository.findTop5ByOrderByRegistrationDateDesc();
        List<Employee> latestFiveHiredEmployees = employeeRepository.findTop5ByOrderByHireDateDesc();
        List<Product> latestFiveRegisteredProducts = productRepository.findTop5ByOrderByCreationDateDesc();
        List<Appointment> latestFiveRegisteredAppointments = appointmentRepository.findTop5ByOrderByRegistrationTimestampDesc();
        List<Employee> latestFiveTerminatedEmployees = employeeRepository.findTop5ByTerminationDateIsNotNullOrderByTerminationDateDesc();
        List<Appointment> latestFiveCompletedAppointments = appointmentRepository.findTop5ByCurrentStatusOrderByRegistrationTimestampDesc(AppointmentStatus.FINALIZADO);
        List<Appointment> latestFiveCanceledAppointments = appointmentRepository.findTop5ByCurrentStatusOrderByRegistrationTimestampDesc(AppointmentStatus.CANCELADO);

        return Stream.of(
                        latestFiveRegisteredClients.stream().map(this::mapNewClientToRecentActivityDTO),
                        latestFiveHiredEmployees.stream().map(this::mapNewEmployeeToRecentActivityDTO),
                        latestFiveRegisteredProducts.stream().map(this::mapNewProductToRecentActivityDTO),
                        latestFiveRegisteredAppointments.stream().map(this::mapNewAppointmentToRecentActivityDTO),
                        latestFiveTerminatedEmployees.stream().map(this::mapTerminatedEmployeeToRecentActivityDTO),
                        latestFiveCompletedAppointments.stream().map(this::mapCompletedAppointmentToRecentActivityDTO),
                        latestFiveCanceledAppointments.stream().map(this::mapCanceledAppointmentToRecentActivityDTO)
                ).flatMap(Function.identity())
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(RecentActivityDTO::getTimestamp).reversed())
                .limit(TOP_RESULTS_VALUE)
                .toList();
    }

    private RecentActivityDTO mapNewClientToRecentActivityDTO(Client client) {

        if (client == null) return null;

        if (client.getRegistrationDate() == null) throw new NullPointerException();

        return buildRecentActivity(NEW_CLIENT_REGISTERED_STRING, EventType.NUEVO_CLIENTE,
                client.getRegistrationDate().atStartOfDay(), resolveFullName(client.getFirstName(), client.getLastName()));
    }

    private RecentActivityDTO mapNewEmployeeToRecentActivityDTO(Employee employee) {

        if (employee == null) return null;

        return buildRecentActivity(NEW_EMPLOYEE_REGISTERED_STRING, EventType.NUEVO_EMPLEADO,
                employee.getHireDate().atStartOfDay(), resolveFullName(employee.getFirstName(), employee.getLastName()));
    }

    private RecentActivityDTO mapNewProductToRecentActivityDTO(Product product) {

        if (product == null) return null;

        return buildRecentActivity(NEW_PRODUCT_ON_STOCK, EventType.NUEVO_PRODUCTO,
                product.getCreationDate(), product.getName());
    }

    private RecentActivityDTO mapNewAppointmentToRecentActivityDTO(Appointment appointment) {

        if (appointment == null) return null;

        if (appointment.getEmployee() == null) throw new NullPointerException();

        return mapAppointmentToRecentActivity(appointment, NEW_APPOINTMENT_REGISTERED_STRING, EventType.NUEVO_TURNO);
    }

    private RecentActivityDTO mapTerminatedEmployeeToRecentActivityDTO(Employee employee) {

        if (employee == null) return null;

        return buildRecentActivity(TERMINATED_EMPLOYEE_STRING, EventType.EMPLEADO_DESVINCULADO,
                employee.getTerminationDate().atStartOfDay(), resolveFullName(employee.getFirstName(), employee.getLastName()));
    }

    private RecentActivityDTO mapCompletedAppointmentToRecentActivityDTO(Appointment appointment) {

        if (appointment == null) return null;

        if (appointment.getEmployee() == null) throw new NullPointerException();

        return mapAppointmentToRecentActivity(appointment, COMPLETED_APPOINTMENT_STRING, EventType.TURNO_FINALIZADO);
    }

    private RecentActivityDTO mapCanceledAppointmentToRecentActivityDTO(Appointment appointment) {

        if (appointment == null) return null;

        if (appointment.getEmployee() == null) throw new NullPointerException();

        return mapAppointmentToRecentActivity(appointment, CANCELED_APPOINTMENT_STRING, EventType.TURNO_CANCELADO);
    }

    private RecentActivityDTO mapAppointmentToRecentActivity(Appointment appointment, String textTemplate, EventType eventType) {

        return buildRecentActivity(textTemplate, eventType, appointment.getModifiedDate(),
                resolveClientFirstName(appointment), appointment.getEmployee().getFirstName());
    }

    private RecentActivityDTO buildRecentActivity(String textTemplate, EventType eventType, LocalDateTime timestamp, String... textArgs) {

        String textToAttach = String.join(" ", textTemplate, String.join(" ", textArgs));

        return RecentActivityDTO.builder()
                .eventType(eventType)
                .text(textToAttach)
                .timestamp(timestamp)
                .build();
    }

    private String resolveFullName(String firstName, String lastName) {

        return firstName + " " + lastName;
    }

    private String resolveClientFirstName(Appointment appointment) {

        if (appointment.getClient() != null) return appointment.getClient().getFirstName();

        return appointment.getGuestFirstName() != null ? appointment.getGuestFirstName() : "";
    }
}
