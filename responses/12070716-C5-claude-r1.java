protected void processProperties(final Properties properties) throws ParseException {
        if (properties == null) {
            return;
        }
        for (final Enumeration<?> e = properties.propertyNames(); e.hasMoreElements();) {
            final String option = e.nextElement().toString();
            final Option opt = resolveDefaultOption(option);
            if (!cmd.hasOption(option) && !isOptionGroupSelected(opt)) {
                final String value = properties.getProperty(option);
                if (!applyDefaultValue(opt, value)) {
                    continue;
                }
                cmd.addOption(opt);
                updateRequiredOptions(opt);
            }
        }
    }

    private Option resolveDefaultOption(final String option) throws UnrecognizedOptionException {
        final Option opt = options.getOption(option);
        if (opt == null) {
            throw new UnrecognizedOptionException("Default option wasn't defined", option);
        }
        return opt;
    }

    private boolean isOptionGroupSelected(final Option opt) {
        final OptionGroup optionGroup = options.getOptionGroup(opt);
        return optionGroup != null && optionGroup.isSelected();
    }

    private boolean applyDefaultValue(final Option opt, final String value) {
        if (opt.hasArg()) {
            if (opt.isValuesEmpty()) {
                addDefaultValue(opt, value);
            }
            return true;
        }
        return isTruthyDefault(value);
    }

    private void addDefaultValue(final Option opt, final String value) {
        try {
            opt.processValue(value);
        } catch (final RuntimeException exp) { // NOPMD
        }
    }

    private boolean isTruthyDefault(final String value) {
        return "yes".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equalsIgnoreCase(value);
    }