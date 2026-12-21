package com.example.PassDispatch.PassDispatch.entity;

public enum States {

    JAMMU_AND_KASHMIR("01"),
    HIMACHAL_PRADESH("02"),
    PUNJAB("03"),
    CHANDIGARH("04"),
    UTTARAKHAND("05"),
    HARYANA("06"),
    DELHI("07"),
    RAJASTHAN("08"),
    UTTAR_PRADESH("09"),
    BIHAR("10"),
    SIKKIM("11"),
    ARUNACHAL_PRADESH("12"),
    NAGALAND("13"),
    MANIPUR("14"),
    MIZORAM("15"),
    TRIPURA("16"),
    MEGHALAYA("17"),
    ASSAM("18"),
    WEST_BENGAL("19"),
    JHARKHAND("20"),
    ODISHA("21"),
    CHHATTISGARH("22"),
    MADHYA_PRADESH("23"),
    GUJARAT("24"),
    DAMAN_AND_DIU("25"),
    DADRA_AND_NAGAR_HAVELI("26"),
    MAHARASHTRA("27"),
    ANDHRA_PRADESH("28"),
    KARNATAKA("29"),
    GOA("30"),
    LAKSHADWEEP("31"),
    KERALA("32"),
    TAMIL_NADU("33"),
    PUDUCHERRY("34"),
    ANDAMAN_AND_NICOBAR_ISLANDS("35"),
    TELANGANA("36"),
    ANDHRA_PRADESH_NEW("37"),
    LADAKH("38");

    private final String stateCode;

    States(String stateCode) {
        this.stateCode = stateCode;
    }

    public String getStateCode() {
        return stateCode;
    }
}