protected void processProperties(final Properties properties) throws ParseException {
        if (properties == null) {
            return;
        }
        for (final Enumeration<?> e = properties.propertyNames(); e.hasMoreElements();) {
            final String option = e.nextElement().toString();
            processProperty(properties, option);
        }
    }

    private void processProperty(final Properties properties, final String option) throws ParseException {
        final Option opt = getDefinedOption(option);
        final boolean selected = isGroupSelected(opt);
        if (!cmd.hasOption(option) && !selected) {
            final String value = properties.getProperty(option);
            if (acceptPropertyValue(opt, value)) {
                cmd.addOption(opt);
                updateRequiredOptions(opt);
            }
        }
    }

    private Option getDefinedOption(final String option) throws ParseException {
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

    private boolean acceptPropertyValue(final Option opt, final String value) {
        if (opt.hasArg()) {
            if (opt.isValuesEmpty()) {
                processValueQuietly(opt, value);
            }
            return true;
        }
        return isTrueValue(value);
    }

    private void processValueQuietly(final Option opt, final String value) {
        try {
            opt.processValue(value);
        } catch (final RuntimeException exp) { // NOPMD
        }
    }

    private boolean isTrueValue(final String value) {
        return "yes".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equalsIgnoreCase(value);
    }