protected void processProperties(final Properties properties) throws ParseException {
        if (properties == null) {
            return;
        }
        for (final Enumeration<?> e = properties.propertyNames(); e.hasMoreElements();) {
            final String option = e.nextElement().toString();
            final Option opt = getDefinedOption(option);
            final boolean selected = isOptionGroupSelected(opt);
            if (!cmd.hasOption(option) && !selected) {
                processPropertyValue(opt, properties.getProperty(option));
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

    private boolean isOptionGroupSelected(final Option opt) {
        final OptionGroup optionGroup = options.getOptionGroup(opt);
        return optionGroup != null && optionGroup.isSelected();
    }

    private void processPropertyValue(final Option opt, final String value) throws ParseException {
        if (opt.hasArg()) {
            processValueIfEmpty(opt, value);
        } else if (!isTrueValue(value)) {
            return;
        }
        cmd.addOption(opt);
        updateRequiredOptions(opt);
    }

    private void processValueIfEmpty(final Option opt, final String value) {
        if (opt.isValuesEmpty()) {
            try {
                opt.processValue(value);
            } catch (final RuntimeException exp) { // NOPMD
                // if we cannot add the value don't worry about it
            }
        }
    }

    private boolean isTrueValue(final String value) {
        return "yes".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equalsIgnoreCase(value);
    }