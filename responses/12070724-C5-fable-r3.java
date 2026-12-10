protected void processProperties(final Properties properties) throws ParseException {
        if (properties == null) {
            return;
        }
        for (final Enumeration<?> e = properties.propertyNames(); e.hasMoreElements();) {
            final String option = e.nextElement().toString();
            final Option opt = options.getOption(option);
            if (opt == null) {
                throw new UnrecognizedOptionException("Default option wasn't defined", option);
            }
            if (!cmd.hasOption(option) && !isGroupSelected(opt)) {
                processPropertyValue(opt, properties.getProperty(option));
            }
        }
    }

    private boolean isGroupSelected(final Option opt) {
        final OptionGroup optionGroup = options.getOptionGroup(opt);
        return optionGroup != null && optionGroup.isSelected();
    }

    private void processPropertyValue(final Option opt, final String value) throws ParseException {
        if (opt.hasArg()) {
            addPropertyValue(opt, value);
        } else if (!isTrueValue(value)) {
            return;
        }
        cmd.addOption(opt);
        updateRequiredOptions(opt);
    }

    private void addPropertyValue(final Option opt, final String value) {
        if (opt.isValuesEmpty()) {
            try {
                opt.processValue(value);
            } catch (final RuntimeException exp) { // NOPMD
            }
        }
    }

    private boolean isTrueValue(final String value) {
        return "yes".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equalsIgnoreCase(value);
    }