package com.alianga.scheduletask.common;

import ch.qos.logback.core.Context;
import ch.qos.logback.core.spi.PropertyDefiner;
import ch.qos.logback.core.status.Status;
import top.wys.utils.DataUtils;

public class GetIpCustomProperty implements PropertyDefiner {
    @Override
    public String getPropertyValue() {
        return DataUtils.getLocalHostIP();
    }

    @Override
    public Context getContext() {
        return null;
    }

    @Override
    public void setContext(Context context) {
        // TODO implement this method
    }

    @Override
    public void addStatus(Status status) {
        // TODO implement this method
    }

    @Override
    public void addInfo(String s) {
        // TODO implement this method
    }

    @Override
    public void addInfo(String s, Throwable throwable) {
        // TODO implement this method
    }

    @Override
    public void addWarn(String s) {
        // TODO implement this method
    }

    @Override
    public void addWarn(String s, Throwable throwable) {
        // TODO implement this method
    }

    @Override
    public void addError(String s) {
        // TODO implement this method
    }

    @Override
    public void addError(String s, Throwable throwable) {
        // TODO implement this method
    }
}
