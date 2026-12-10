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
            if (!cmd.hasOption(option) && !isOptionGroupSelected(opt)) {
                final String value = properties.getProperty(option);
                if (opt.hasArg()) {
                    processPropertyArgument(opt, value);
                } else if (!isEnabledFlagValue(value)) {
                    continue;
                }
                cmd.addOption(opt);
                updateRequiredOptions(opt);
            }
        }
    }

    private boolean isOptionGroupSelected(final Option opt) {
        final OptionGroup optionGroup = options.getOptionGroup(opt);
        return optionGroup != null && optionGroup.isSelected();
    }

    private void processPropertyArgument(final Option opt, final String value) {
        if (opt.isValuesEmpty()) {
            try {
                opt.processValue(value);
            } catch (final RuntimeException exp) { // NOPMD
                // if we cannot add the value don't worry about it
            }
        }
    }

    private boolean isEnabledFlagValue(final String value) {
        return "yes".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equalsIgnoreCase(value);
    }