protected void processProperties(final Properties properties) throws ParseException {
        if (properties == null) {
            return;
        }
        for (final Enumeration<?> e = properties.propertyNames(); e.hasMoreElements();) {
            processProperty(properties, e.nextElement().toString());
        }
    }

    private void processProperty(final Properties properties, final String option) throws ParseException {
        final Option opt = options.getOption(option);
        if (opt == null) {
            throw new UnrecognizedOptionException("Default option wasn't defined", option);
        }
        final boolean selected = isOptionGroupSelected(opt);
        if (cmd.hasOption(option) || selected) {
            return;
        }
        final String value = properties.getProperty(option);
        if (opt.hasArg()) {
            processOptionValue(opt, value);
        } else if (!isEnabledValue(value)) {
            return;
        }
        cmd.addOption(opt);
        updateRequiredOptions(opt);
    }

    private boolean isOptionGroupSelected(final Option opt) {
        final OptionGroup optionGroup = options.getOptionGroup(opt);
        return optionGroup != null && optionGroup.isSelected();
    }

    private void processOptionValue(final Option opt, final String value) {
        if (opt.isValuesEmpty()) {
            try {
                opt.processValue(value);
            } catch (final RuntimeException exp) { // NOPMD
                // if we cannot add the value don't worry about it
            }
        }
    }

    private static boolean isEnabledValue(final String value) {
        return "yes".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equalsIgnoreCase(value);
    }