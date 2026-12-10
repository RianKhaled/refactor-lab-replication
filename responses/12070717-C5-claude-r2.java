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
        if (isOptionAlreadySelected(opt, option)) {
            return;
        }
        final String value = properties.getProperty(option);
        if (opt.hasArg()) {
            applyDefaultValue(opt, value);
        } else if (!isEnabledValue(value)) {
            return;
        }
        cmd.addOption(opt);
        updateRequiredOptions(opt);
    }

    private boolean isOptionAlreadySelected(final Option opt, final String option) {
        final OptionGroup optionGroup = options.getOptionGroup(opt);
        final boolean selected = optionGroup != null && optionGroup.isSelected();
        return cmd.hasOption(option) || selected;
    }

    private void applyDefaultValue(final Option opt, final String value) {
        if (opt.isValuesEmpty()) {
            try {
                opt.processValue(value);
            } catch (final RuntimeException exp) { // NOPMD
            }
        }
    }

    private boolean isEnabledValue(final String value) {
        return "yes".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equalsIgnoreCase(value);
    }