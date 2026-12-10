protected void processProperties(final Properties properties) throws ParseException {
        if (properties == null) {
            return;
        }
        for (final Enumeration<?> e = properties.propertyNames(); e.hasMoreElements();) {
            processProperty(e.nextElement().toString(), properties);
        }
    }

    private void processProperty(final String option, final Properties properties) throws ParseException {
        final Option opt = options.getOption(option);
        if (opt == null) {
            throw new UnrecognizedOptionException("Default option wasn't defined", option);
        }
        final OptionGroup optionGroup = options.getOptionGroup(opt);
        final boolean selected = optionGroup != null && optionGroup.isSelected();
        if (!cmd.hasOption(option) && !selected) {
            final String value = properties.getProperty(option);
            if (processPropertyValue(opt, value)) {
                cmd.addOption(opt);
                updateRequiredOptions(opt);
            }
        }
    }

    private boolean processPropertyValue(final Option opt, final String value) {
        if (opt.hasArg()) {
            if (opt.isValuesEmpty()) {
                try {
                    opt.processValue(value);
                } catch (final RuntimeException exp) {
                }
            }
            return true;
        }
        return "yes".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equalsIgnoreCase(value);
    }