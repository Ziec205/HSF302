/* Morning Leaf Cafe design tokens for the Tailwind CDN build (loaded by layouts/master.html). */
tailwind.config = {
    theme: {
        extend: {
            colors: {
                'forest-green': '#118B50', 'sage-mint': '#5DB996', 'lime-yellow': '#E3F0AF', 'morning-cream': '#FBF6E9',
                'primary': '#006D3C', 'on-primary': '#FFFFFF', 'primary-container': '#C2FFD1', 'on-primary-container': '#00210E',
                'secondary': '#238666', 'on-secondary': '#060606', 'secondary-container': '#E3F0AF', 'on-secondary-container': '#171E00',
                'tertiary': '#5DB996', 'on-tertiary': '#002116',
                'surface': '#FFFFFF', 'surface-container-low': '#FBF6E9', 'surface-container': '#F5F0E4', 'surface-container-high': '#E7E2D6',
                'on-surface': '#1D1C14', 'on-surface-variant': '#49473E', 'outline': '#7A776D', 'outline-variant': '#E7E2D6',
                'success': '#118B50', 'warning': '#B45309', 'on-warning': '#FFFFFF',
                'error': '#BA1A1A', 'on-error': '#FFFFFF', 'error-container': '#FFDAD6', 'on-error-container': '#410002'
            },
            borderRadius: {'sm': '6px', 'DEFAULT': '12px', 'md': '16px', 'lg': '20px', 'xl': '24px', 'full': '9999px'},
            spacing: {'gutter-xs': '4px', 'gutter-sm': '8px', 'gutter-md': '16px', 'gutter-lg': '24px', 'gutter-xl': '32px', 'section': '48px', 'page-margin': '24px'},
            fontFamily: {
                'serif-editorial': ['"Be Vietnam Pro"', 'system-ui', 'sans-serif'],
                'display': ['"Be Vietnam Pro"', 'system-ui', 'sans-serif'],
                'headline': ['"Be Vietnam Pro"', 'system-ui', 'sans-serif'],
                'title': ['"Be Vietnam Pro"', 'system-ui', 'sans-serif'],
                'body': ['"Be Vietnam Pro"', 'system-ui', 'sans-serif'],
                'label': ['"Be Vietnam Pro"', 'system-ui', 'sans-serif'],
                'mono': ['"Be Vietnam Pro"', 'system-ui', 'sans-serif']
            },
            fontSize: {
                'display-lg': ['48px', {lineHeight: '56px', letterSpacing: '-0.5px', fontWeight: '400'}],
                'headline-lg': ['36px', {lineHeight: '44px', letterSpacing: '-0.25px', fontWeight: '400'}],
                'headline-md': ['24px', {lineHeight: '30px', fontWeight: '400'}],
                'headline-sm': ['20px', {lineHeight: '26px', fontWeight: '400'}],
                'title-lg': ['18px', {lineHeight: '24px', fontWeight: '600'}],
                'title-md': ['16px', {lineHeight: '22px', fontWeight: '600'}],
                'body-lg': ['16px', {lineHeight: '24px', fontWeight: '400'}],
                'body-md': ['14px', {lineHeight: '20px', fontWeight: '400'}],
                'label-lg': ['14px', {lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600'}],
                'label-md': ['12px', {lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600'}],
                'label-sm': ['11px', {lineHeight: '14px', letterSpacing: '0.2px', fontWeight: '500'}],
                'mono-md': ['14px', {lineHeight: '20px', fontWeight: '500'}],
                'mono-lg': ['20px', {lineHeight: '26px', fontWeight: '600'}]
            },
            transitionDuration: {'state-change': '120ms', 'surface-enter': '240ms'}
        }
    }
};
