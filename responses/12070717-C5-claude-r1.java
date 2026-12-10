protected void processProperties(final Properties properties) throws ParseException {
        if (properties == null) {
            return;
        }
        for (final Enumeration<?> e = properties.propertyNames(); e.hasMoreElements();) {
            final String option = e.nextElement().toString();
            final Option opt = getDefinedOption(option);
            if (!cmd.hasOption(option) && !isGroupSelected(opt)) {
                final String value = properties.getProperty(option);
                if (opt.hasArg()) {
                    addDefaultValueIfEmpty(opt, value);
                } else if (!isTruthy(value)) {
                    continue;
                }
                cmd.addOption(opt);
                updateRequiredOptions(opt);
            }
        }
    }

    private Option getDefinedOption(final String option) throws UnrecognizedOptionException {
        final Option opt = options.getOption(option);
        if (opt == null) {
            throw new UnrecognizedOptionException("Default option wasn't defined", option);
        }
        return opt;
    }

    private boolean isGroupSelected(final Option opt) {
        final OptionGroup optionGroup = options.getOptionGroup(opt);
        return optionGroup != null && optionGroup.isSelected();
    }

    private void addDefaultValueIfEmpty(final Option opt, final String value) {
        if (opt.isValuesEmpty()) {
            try {
                opt.processValue(value);
            } catch (final RuntimeException exp) { // NOPMD
            }
        }
    }

    private boolean isTruthy(final String value) {
        return "yes".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equalsIgnoreCase(value);
    }