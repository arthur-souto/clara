package io.github.arthursouto.claraapi.customers.domain.model;

public record CustomerData(String name, String phone, String address, boolean testCustomer, boolean doNotContact) {

    @Override
    public String toString() {
        return "CustomerData[testCustomer=" + testCustomer + ", doNotContact=" + doNotContact + "]";
    }
}
