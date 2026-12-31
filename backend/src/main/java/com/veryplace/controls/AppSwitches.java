package com.veryplace.controls;

/** Every part is on until the admin turns it off. */
public interface AppSwitches {

    boolean isOn(AppSwitch part);

    /** @throws SwitchedOffException when the admin turned this part off */
    void check(AppSwitch part);

    /** Only for the module {@code admin}. */
    void change(AppSwitch part, boolean isOn);
}
