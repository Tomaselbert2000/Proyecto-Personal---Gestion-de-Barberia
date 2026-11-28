package com.repository;

import com.dto.stats.MonthlyAppointmentCountDTO;
import com.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    List<Employee> findTop5ByOrderByHireDateDesc();

    List<Employee> findTop5ByTerminationDateIsNotNullOrderByTerminationDateDesc();

    @Query("SELECT COUNT(E.employeeID) FROM Employee AS E WHERE E.isActive = TRUE")
    Long getActiveEmployees();

    /**
     * Realiza una búsqueda en vivo (live search) de empleados aplicando múltiples filtros simultáneamente.
     * La consulta utiliza lógica de nulo seguro para permitir que los parámetros opcionales no filtren el resultado.
     *
     * <p>Los criterios de búsqueda son:</p>
     * <ul>
     *   <li><b>Nombre:</b> Filtra si el nombre completo (concatenado) coincide parcialmente con la cadena proporcionada, ignorando mayúsculas y minúsculas.</li>
     *   <li><b>Estado:</b> Filtra por estado exacto (activo/inactivo) si se proporciona; si es {@code null}, no aplica filtro.</li>
     *   <li><b>Rango de Fecha:</b> Filtra empleados cuya fecha de contratación cae dentro del rango especificado (inclusive).</li>
     * </ul>
     *
     * @param employeeName   El nombre del empleado a buscar (soporta coincidencia parcial). Si es {@code null}, no se filtra por nombre.
     * @param selectedStatus El estado actual del empleado a filtrar. Si es {@code null}, no se filtra por estado.
     * @param startDate      El inicio del rango temporal para filtrar las contrataciones.
     * @param endDate        El fin del rango temporal para filtrar las contrataciones.
     * @return Una lista de empleados que cumplen con todos los criterios de filtro aplicados.
     */
    @Query("""
            SELECT e FROM Employee e WHERE (:employeeName IS NULL OR LOWER(CONCAT(e.firstName, ' ', e.lastName)) LIKE LOWER(CONCAT('%', :employeeName, '%'))) AND (:selectedStatus IS NULL OR e.isActive =:selectedStatus) AND (:startDate IS NULL OR :startDate <= e.hireDate) AND (:endDate IS NULL OR :endDate >= e.hireDate)""")
    List<Employee> liveSearchWithFilters(
            @Param("employeeName") String employeeName,
            @Param("selectedStatus") Boolean selectedStatus,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("SELECT COUNT(a.appointmentID) FROM Appointment a WHERE a.employee.employeeID =:employeeID AND a.startDateTime BETWEEN :startDate AND :endDate")
    Long getMonthlyAppointmentsByEmployee(
            @Param("employeeID") Long employeeID,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query("""
             SELECT new com.dto.stats.MonthlyAppointmentCountDTO(
             a.employee.employeeID,
             COUNT(a.appointmentID))
             FROM Appointment a
             WHERE a.employee.employeeID IN (:employeeIDs)
             AND a.startDateTime BETWEEN :startDate AND :endDate
             GROUP BY a.employee.employeeID
            """)
    List<MonthlyAppointmentCountDTO> countMonthlyAppointmentsBatch(
            @Param("employeeIDs") List<Long> employeeIDs,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );
}