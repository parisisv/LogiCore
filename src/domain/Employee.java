package domain;

public final class Employee {
    private final String id;
    private final EmployeeRole role;
    private final boolean active;

    public Employee(String id, EmployeeRole role, boolean active) {
        this.id = id;
        this.role = role;
        this.active = active;
    }

    public String getId() {
        return id;
    }

    public boolean canRegisterOrders() {
        return active && role == EmployeeRole.OFFICE;
    }

    public boolean canViewOrders() {
        return active && (role == EmployeeRole.OFFICE
                || role == EmployeeRole.WAREHOUSE
                || role == EmployeeRole.MANAGER);
    }

    public boolean canViewWarehouseWorklist() {
        return active && (role == EmployeeRole.WAREHOUSE
                || role == EmployeeRole.MANAGER);
    }

    public boolean canStartPreparation() {
        return active && role == EmployeeRole.WAREHOUSE;
    }
}
